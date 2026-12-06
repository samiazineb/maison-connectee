package ma.projet.maisonconnectee.agent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;

/**
 * Retrouve les pièces et les appareils dont parle une phrase : « le salon », « la lampe de
 * chevet », « les volets des chambres »... (T9.1, T9.2).
 *
 * <p>La recherche se fait sur des textes normalisés ({@link Texte}) et tolère les pluriels et les
 * variantes : « chambre des parents » trouve « Chambre parentale ». Une correspondance est
 * <b>forte</b> quand tous les mots du nom sont présents, <b>faible</b> quand un seul l'est
 * (« chambre » désigne les deux chambres) : c'est ce qui permet de détecter une demande ambiguë.
 */
public final class ResolveurCibles {

    // Mots qui désignent la maison entière.
    private static final List<String> MAISON = List.of("maison", "partout", "toute la maison", "tout", "logement");

    // Mots qui ne suffisent pas à reconnaître un appareil précis (ils désignent une famille).
    private static final Set<String> MOTS_GENERIQUES = new HashSet<>(List.of(
            "capteur", "detecteur", "temperature", "humidite", "luminosite", "mouvement", "ouverture",
            "fumee", "fenetre"));

    static {
        for (Famille famille : Famille.values()) {
            MOTS_GENERIQUES.addAll(famille.getMotsCles());
        }
    }

    private final Maison maison;

    /**
     * Crée le résolveur.
     *
     * @param maison la maison où chercher
     */
    public ResolveurCibles(Maison maison) {
        this.maison = Objects.requireNonNull(maison);
    }

    /**
     * Retourne la maison.
     *
     * @return la maison
     */
    public Maison getMaison() {
        return maison;
    }

    // ----- Pièces -----

    /**
     * Les pièces citées dans un texte : d'abord les correspondances fortes ; s'il n'y en a pas,
     * les faibles (plusieurs pièces possibles = demande peut-être ambiguë).
     *
     * @param texte une phrase ou un nom de pièce
     * @return les pièces trouvées, dans l'ordre de la maison ; vide si aucune
     */
    public List<Piece> piecesCitees(String texte) {
        List<String> mots = Texte.mots(Texte.normaliser(texte));
        List<Piece> fortes = new ArrayList<>();
        List<Piece> faibles = new ArrayList<>();
        for (Piece piece : maison.getPieces()) {
            List<String> motsPiece = Texte.motsUtiles(piece.getNom());
            if (!motsPiece.isEmpty() && motsPiece.stream().allMatch(m -> Texte.contientMot(mots, m))) {
                fortes.add(piece);
            } else if (motsPiece.stream().anyMatch(m -> Texte.contientMot(mots, m))) {
                faibles.add(piece);
            }
        }
        return fortes.isEmpty() ? faibles : fortes;
    }

    /**
     * Indique si un texte désigne toute la maison (« partout », « toute la maison »...).
     *
     * @param texte le texte
     * @return {@code true} pour toute la maison
     */
    public boolean designeLaMaison(String texte) {
        String normalise = Texte.normaliser(texte);
        return MAISON.stream().anyMatch(m -> Texte.contientExpression(normalise, m))
                || Texte.normaliser(maison.getNom()).equals(normalise);
    }

    /**
     * Les zones désignées par un argument « pièce » : une ou plusieurs pièces, ou la maison.
     *
     * @param texte le nom d'une pièce, éventuellement approximatif (« les chambres »)
     * @return les zones, jamais vide
     * @throws ArgumentInvalideException si aucune pièce ne correspond, ou si le texte est ambigu
     *                                   (« chambre » au singulier alors qu'il y en a deux)
     */
    public List<ElementMaison> zones(String texte) {
        if (designeLaMaison(texte)) {
            return List.of(maison);
        }
        Optional<Piece> exacte = maison.trouverPiece(texte.strip());
        if (exacte.isPresent()) {
            return List.of(exacte.get());
        }
        List<Piece> pieces = piecesCitees(texte);
        if (pieces.isEmpty()) {
            throw new ArgumentInvalideException("Je ne connais pas de pièce « " + texte + " ». Pièces : "
                    + noms(maison.getPieces().stream().map(Piece::getNom).toList()) + ".");
        }
        if (pieces.size() > 1 && !estAuPluriel(texte) && !toutesFortes(pieces, texte)) {
            throw new ArgumentInvalideException("« " + texte + " » peut désigner : "
                    + noms(pieces.stream().map(Piece::getNom).toList()) + ". Laquelle ?");
        }
        return List.copyOf(pieces);
    }

    // ----- Appareils -----

    /**
     * Les appareils nommés dans un texte : « la lampe de chevet », « le lampadaire », « la prise TV ».
     *
     * <p>Un appareil est trouvé si tous les mots de son nom sont présents, ou si la phrase cite un
     * mot qui n'appartient qu'à lui (« chevet », « lampadaire », « TV »). Les mots génériques
     * (« lampe », « volet ») et les noms de pièces ne suffisent pas : « la lampe » ne désigne pas
     * un appareil précis.
     *
     * @param texte une phrase ou un nom d'appareil
     * @return les appareils trouvés ; vide si la phrase ne nomme aucun appareil précis
     */
    public List<Appareil> appareilsNommes(String texte) {
        Optional<Appareil> exact = maison.getAppareils().stream()
                .filter(a -> a.getNom().equalsIgnoreCase(texte.strip())).findFirst();
        if (exact.isPresent()) {
            return List.of(exact.get());
        }
        List<String> mots = Texte.mots(Texte.normaliser(texte).replace("television", "tv").replace("tele", "tv"));
        Set<String> motsDesPieces = maison.getPieces().stream()
                .flatMap(p -> Texte.motsUtiles(p.getNom()).stream()).collect(Collectors.toSet());
        List<Appareil> complets = new ArrayList<>();
        List<Appareil> distinctifs = new ArrayList<>();
        for (Appareil appareil : maison.getAppareils()) {
            List<String> motsNom = Texte.motsUtiles(appareil.getNom());
            if (!motsNom.isEmpty() && motsNom.stream().allMatch(m -> Texte.contientMot(mots, m))) {
                complets.add(appareil);
            } else if (motsNom.stream()
                    .filter(m -> !MOTS_GENERIQUES.contains(m) && !motsDesPieces.contains(m) && m.length() > 1)
                    .anyMatch(m -> Texte.contientMot(mots, m))) {
                distinctifs.add(appareil);
            }
        }
        return complets.isEmpty() ? distinctifs : complets;
    }

    /**
     * Trouve les appareils visés par une commande, à partir des arguments d'un outil.
     *
     * @param piece       la pièce (absente = toute la maison)
     * @param appareil    le nom d'un appareil précis (prioritaire sur la famille)
     * @param famille     la famille d'appareils visée (absente = {@code parDefaut})
     * @param parDefaut   la famille prise si aucune n'est donnée ({@code null} = tous les appareils)
     * @param compatible  les appareils sur lesquels la commande a un sens
     * @param verbe       le verbe de la commande, pour les messages (« allumer »)
     * @return les appareils visés, jamais vide
     * @throws ArgumentInvalideException si rien ne correspond
     */
    public List<Appareil> cibles(Optional<String> piece, Optional<String> appareil, Optional<Famille> famille,
                                 Famille parDefaut, Predicate<Appareil> compatible, String verbe) {
        List<ElementMaison> zones = piece.map(this::zones).orElse(List.of(maison));
        Set<Appareil> dansLaZone = zones.stream().flatMap(z -> z.getAppareils().stream())
                .collect(Collectors.toSet());
        String nomZone = piece.isEmpty() ? "la maison" : noms(zones.stream().map(ElementMaison::getNom).toList());

        if (appareil.isPresent()) {
            List<Appareil> nommes = appareilsNommes(appareil.get()).stream().filter(dansLaZone::contains).toList();
            if (nommes.isEmpty()) {
                throw new ArgumentInvalideException("Je ne trouve pas d'appareil « " + appareil.get() + " »"
                        + (piece.isPresent() ? " dans " + nomZone : "") + ".");
            }
            List<Appareil> possibles = nommes.stream().filter(compatible).toList();
            if (possibles.isEmpty()) {
                throw new ArgumentInvalideException("On ne peut pas " + verbe + " « " + nommes.get(0).getNom() + " ».");
            }
            return possibles;
        }

        Famille voulue = famille.orElse(parDefaut);
        List<Appareil> resultat = zones.stream().flatMap(z -> z.getAppareils().stream())
                .filter(a -> voulue == null || voulue.contient(a))
                .filter(compatible)
                .distinct()
                .toList();
        if (resultat.isEmpty()) {
            String quoi = voulue == null ? "d'appareil" : "de " + voulue.getLibelle().replaceFirst("^(les |le |la |l')", "");
            throw new ArgumentInvalideException("Il n'y a pas " + quoi + " à " + verbe + " dans " + nomZone + ".");
        }
        return resultat;
    }

    // ----- Outils -----

    /**
     * Joint des noms en français : « A », « A et B », « A, B et C ».
     *
     * @param noms les noms
     * @return le texte
     */
    public static String noms(List<String> noms) {
        if (noms.isEmpty()) {
            return "";
        }
        if (noms.size() == 1) {
            return noms.get(0);
        }
        return String.join(", ", noms.subList(0, noms.size() - 1)) + " et " + noms.get(noms.size() - 1);
    }

    /**
     * Joint les noms d'appareils.
     *
     * @param appareils les appareils
     * @return par exemple « Lampadaire et Plafonnier du salon »
     */
    public static String nomsAppareils(List<? extends Appareil> appareils) {
        return noms(appareils.stream().map(Appareil::getNom).toList());
    }

    private static boolean estAuPluriel(String texte) {
        return Texte.mots(Texte.normaliser(texte)).stream()
                .anyMatch(m -> m.length() > 3 && m.endsWith("s") && !m.endsWith("ss")
                        || m.equals("les") || m.equals("des") || m.equals("toutes") || m.equals("tous"));
    }

    // Plusieurs pièces fortes = la phrase les cite toutes (« le salon et la cuisine »).
    private boolean toutesFortes(List<Piece> pieces, String texte) {
        List<String> mots = Texte.mots(Texte.normaliser(texte));
        return pieces.stream().allMatch(p -> Texte.motsUtiles(p.getNom()).stream().allMatch(m -> Texte.contientMot(mots, m)));
    }
}
