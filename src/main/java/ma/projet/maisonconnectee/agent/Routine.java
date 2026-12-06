package ma.projet.maisonconnectee.agent;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import ma.projet.maisonconnectee.agent.outil.OutilCommande;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capteur.CapteurOuverture;

/**
 * Les objectifs en plusieurs étapes que l'agent local sait préparer : la nuit, le départ, le
 * retour, le réveil (T9.5).
 *
 * <p>Contrairement à un scénario (une liste d'actions figée, phase 5), une routine
 * <b>regarde la maison</b> avant de décider : elle n'éteint la climatisation que si elle tourne,
 * épargne le réfrigérateur, n'allume l'entrée en rentrant que s'il fait nuit, et prévient si une
 * fenêtre est restée ouverte. Chaque constante de l'enum écrit son propre plan (comportement par
 * constante).
 */
public enum Routine {

    NUIT("Je prépare la maison pour la nuit",
            "nuit", "dormir", "coucher", "au lit", "dodo") {
        @Override
        List<Intention> planifier(Maison maison, ResolveurCibles resolveur, LocalTime heure) {
            List<Intention> plan = new ArrayList<>();
            plan.add(Intention.de("eteindre").avec("famille", Famille.LUMIERE.getId()));
            eteindreSiAllumes(maison, plan, Famille.CLIMATISATION, Famille.VENTILATION, Famille.PRISE);
            plan.add(Intention.de("fermer"));
            plan.add(Intention.de("verrouiller"));
            plan.add(Intention.de("allumer").avec("famille", Famille.ALARME.getId()));
            plan.add(Intention.de("regler_temperature").avec("consigne", 19));
            return plan;
        }

        @Override
        List<String> remarques(Maison maison) {
            return ouvertures(maison);
        }
    },

    DEPART("Je prépare la maison pour votre départ",
            "je pars", "je sors", "m en vais", "s en va", "on part", "nous partons", "quitte la maison",
            "je quitte", "depart", "absence", "vacances") {
        @Override
        List<Intention> planifier(Maison maison, ResolveurCibles resolveur, LocalTime heure) {
            List<Intention> plan = new ArrayList<>();
            plan.add(Intention.de("eteindre").avec("famille", OutilCommande.TOUT));
            eteindreSiAllumes(maison, plan, Famille.PRISE);
            plan.add(Intention.de("fermer"));
            plan.add(Intention.de("verrouiller"));
            plan.add(Intention.de("allumer").avec("famille", Famille.ALARME.getId()));
            plan.add(Intention.de("allumer").avec("famille", Famille.CAMERA.getId()));
            plan.add(Intention.de("regler_temperature").avec("consigne", 17));
            return plan;
        }

        @Override
        List<String> remarques(Maison maison) {
            return ouvertures(maison);
        }
    },

    RETOUR("Bon retour ! Je prépare la maison",
            "je rentre", "suis rentre", "de retour", "je suis la", "suis arrive", "on rentre", "nous rentrons") {
        @Override
        List<Intention> planifier(Maison maison, ResolveurCibles resolveur, LocalTime heure) {
            List<Intention> plan = new ArrayList<>();
            plan.add(Intention.de("eteindre").avec("famille", Famille.ALARME.getId()));
            plan.add(Intention.de("deverrouiller"));
            if (faitNuit(heure)) {
                for (String nom : List.of("entree", "salon")) {
                    resolveur.piecesCitees(nom).stream().findFirst().ifPresent(piece ->
                            plan.add(Intention.de("allumer").avec("piece", piece.getNom())));
                }
            } else {
                plan.add(Intention.de("ouvrir"));
            }
            plan.add(Intention.de("regler_temperature").avec("consigne", 21));
            return plan;
        }
    },

    REVEIL("Bonjour ! Je réveille la maison",
            "je me leve", "reveil", "reveille", "debout", "le matin", "bonne journee") {
        @Override
        List<Intention> planifier(Maison maison, ResolveurCibles resolveur, LocalTime heure) {
            List<Intention> plan = new ArrayList<>();
            plan.add(Intention.de("ouvrir"));
            plan.add(Intention.de("eteindre").avec("famille", Famille.ALARME.getId()));
            plan.add(Intention.de("regler_temperature").avec("consigne", 21));
            resolveur.piecesCitees("cuisine").stream().findFirst().ifPresent(piece ->
                    plan.add(Intention.de("allumer").avec("piece", piece.getNom())));
            return plan;
        }
    };

    private final String annonce;
    private final List<String> expressions;

    Routine(String annonce, String... expressions) {
        this.annonce = annonce;
        this.expressions = List.of(expressions);
    }

    /**
     * Prépare les étapes de la routine, d'après l'état actuel de la maison.
     *
     * @param maison    la maison
     * @param resolveur pour retrouver les pièces
     * @param heure     l'heure simulée
     * @return les appels d'outils à faire, dans l'ordre
     */
    abstract List<Intention> planifier(Maison maison, ResolveurCibles resolveur, LocalTime heure);

    /**
     * Les mises en garde à donner avec la routine (fenêtre ouverte...).
     *
     * @param maison la maison
     * @return les remarques, éventuellement aucune
     */
    List<String> remarques(Maison maison) {
        return List.of();
    }

    /**
     * Retourne la phrase qui annonce la routine.
     *
     * @return par exemple « Je prépare la maison pour la nuit »
     */
    public String getAnnonce() {
        return annonce;
    }

    /**
     * Reconnaît une routine dans une phrase.
     *
     * @param phraseNormalisee la phrase, normalisée
     * @return la routine demandée, ou vide
     */
    public static Optional<Routine> reconnaitre(String phraseNormalisee) {
        return Arrays.stream(values())
                .filter(r -> r.expressions.stream().anyMatch(e -> Texte.contientExpression(phraseNormalisee, e)))
                .findFirst();
    }

    // Ajoute une extinction pour chaque appareil allumé de ces familles (sauf le réfrigérateur).
    private static void eteindreSiAllumes(Maison maison, List<Intention> plan, Famille... familles) {
        for (Appareil appareil : maison.getAppareils()) {
            boolean viser = Arrays.stream(familles).anyMatch(f -> f.contient(appareil))
                    && appareil instanceof Allumable allumable && allumable.estAllume()
                    && !estFroid(appareil);
            if (viser) {
                plan.add(Intention.de("eteindre").avec("appareil", appareil.getNom()));
            }
        }
    }

    // Le réfrigérateur et le congélateur ne s'éteignent jamais tout seuls.
    private static boolean estFroid(Appareil appareil) {
        String nom = Texte.normaliser(appareil.getNom());
        return nom.contains("refrigerateur") || nom.contains("frigo") || nom.contains("congelateur");
    }

    private static boolean faitNuit(LocalTime heure) {
        return heure.getHour() >= 19 || heure.getHour() < 7;
    }

    private static List<String> ouvertures(Maison maison) {
        List<String> remarques = new ArrayList<>();
        for (Piece piece : maison.getPieces()) {
            for (CapteurOuverture capteur : piece.getAppareils(CapteurOuverture.class)) {
                if (capteur.estOuvert()) {
                    remarques.add("Attention : « " + capteur.getNom() + " » est ouverte, pensez à la fermer.");
                }
            }
        }
        return remarques;
    }
}
