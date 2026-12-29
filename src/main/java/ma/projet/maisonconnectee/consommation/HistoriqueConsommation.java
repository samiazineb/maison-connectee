package ma.projet.maisonconnectee.consommation;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;

/**
 * Historique de la consommation de chaque appareil, rangé par créneaux de 5 minutes (T7.1).
 *
 * <p>Le moteur de simulation (phase 2) augmente le compteur d'énergie de chaque appareil à
 * chaque battement de l'horloge. L'historique, abonné <b>juste après</b> lui, lit ces
 * compteurs : la différence avec le battement précédent est l'énergie consommée entre les deux.
 *
 * <p>À ×3600, un battement couvre une heure entière : l'énergie est alors <b>répartie</b> sur
 * les douze créneaux de 5 minutes de cette heure, au prorata du temps. La courbe reste ainsi
 * régulière à toutes les vitesses, et le coût heures pleines / creuses reste juste.
 *
 * <p>L'historique est rempli par le fil de l'horloge et lu par l'interface : ses méthodes sont
 * {@code synchronized} et renvoient des copies.
 */
public class HistoriqueConsommation {

    /** Durée d'un créneau de l'historique. */
    public static final Duration CRENEAU = Duration.ofMinutes(5);

    // Pas possibles pour la courbe, du plus fin au plus large (voir pasPour).
    private static final List<Duration> PAS = List.of(Duration.ofMinutes(5), Duration.ofMinutes(10),
            Duration.ofMinutes(15), Duration.ofMinutes(30), Duration.ofHours(1), Duration.ofHours(2),
            Duration.ofHours(3), Duration.ofHours(6), Duration.ofHours(12), Duration.ofDays(1));
    private static final int POINTS_MAX = 72;

    private final Maison maison;
    // « volatile » : peut reculer quand on recharge un historique sauvegardé (T11.1).
    private volatile LocalDateTime origine;
    private LocalDateTime dernierInstant;
    private final Map<Appareil, Double> derniersCompteurs = new HashMap<>();
    // Début du créneau → énergie de chaque appareil pendant ce créneau
    private final NavigableMap<LocalDateTime, Map<Appareil, Double>> creneaux = new TreeMap<>();

    /**
     * Crée l'historique et l'abonne à l'horloge. À créer <b>après</b> le moteur de simulation,
     * pour lire des compteurs déjà mis à jour.
     *
     * @param maison la maison à suivre
     * @param bus    le bus où l'horloge publie ses battements
     * @param debut  l'instant simulé de départ
     */
    public HistoriqueConsommation(Maison maison, EventBus bus, LocalDateTime debut) {
        this.maison = Objects.requireNonNull(maison);
        this.origine = Objects.requireNonNull(debut);
        this.dernierInstant = debut;
        // Ce qui a été consommé avant le début n'appartient pas à l'historique.
        maison.getAppareils().forEach(a -> derniersCompteurs.put(a, a.getEnergieConsommee()));
        bus.abonner(TicTacEvenement.class, e -> enregistrer(e.getInstant()));
    }

    /**
     * Enregistre ce que chaque appareil a consommé depuis le battement précédent.
     * Appelé à chaque battement de l'horloge.
     *
     * @param maintenant l'instant simulé du battement
     */
    public synchronized void enregistrer(LocalDateTime maintenant) {
        if (!maintenant.isAfter(dernierInstant)) {
            return;
        }
        for (Appareil appareil : maison.getAppareils()) {
            double compteur = appareil.getEnergieConsommee();
            // Un appareil ajouté en cours de route part de 0.
            double energie = compteur - derniersCompteurs.getOrDefault(appareil, 0.0);
            derniersCompteurs.put(appareil, compteur);
            if (energie > 0) {
                repartir(appareil, energie, dernierInstant, maintenant);
            }
        }
        dernierInstant = maintenant;
    }

    /**
     * Recharge un historique sauvegardé (T11.1) : ses créneaux s'ajoutent à ceux déjà connus
     * et l'origine recule si besoin. Les compteurs des appareils ne sont pas touchés : l'énergie
     * importée ne sera pas comptée une seconde fois au prochain battement.
     *
     * @param origineSauvegardee l'origine de l'historique sauvegardé
     * @param enregistrements    l'énergie de chaque appareil, créneau par créneau
     */
    public synchronized void importer(LocalDateTime origineSauvegardee, List<Enregistrement> enregistrements) {
        Objects.requireNonNull(origineSauvegardee, "L'origine est obligatoire");
        if (origineSauvegardee.isBefore(origine)) {
            origine = origineSauvegardee;
        }
        for (Enregistrement e : enregistrements) {
            if (e.energieKwh() > 0) {
                creneaux.computeIfAbsent(debutCreneau(e.creneau()), k -> new HashMap<>())
                        .merge(e.appareil(), e.energieKwh(), Double::sum);
            }
        }
    }

    /**
     * Efface l'historique d'un appareil (il vient d'être supprimé de la maison). Comme
     * {@code ON DELETE CASCADE} dans la base : ses relevés disparaissent avec lui.
     *
     * @param appareil l'appareil supprimé
     */
    public synchronized void oublier(Appareil appareil) {
        creneaux.values().forEach(parAppareil -> parAppareil.remove(appareil));
        creneaux.values().removeIf(Map::isEmpty);
    }

    /**
     * Retourne tout l'historique, créneau par créneau (pour la sauvegarde, T11.1).
     *
     * @return une copie de tous les enregistrements, du plus ancien au plus récent
     */
    public synchronized List<Enregistrement> tousLesEnregistrements() {
        List<Enregistrement> liste = new ArrayList<>();
        creneaux.forEach((c, parAppareil) ->
                parAppareil.forEach((a, kwh) -> liste.add(new Enregistrement(c, a, kwh))));
        return liste;
    }

    // Partage l'énergie entre les créneaux couverts par l'intervalle [debut, fin], au prorata.
    private void repartir(Appareil appareil, double energie, LocalDateTime debut, LocalDateTime fin) {
        double duree = secondes(debut, fin);
        for (LocalDateTime c = debutCreneau(debut); c.isBefore(fin); c = c.plus(CRENEAU)) {
            LocalDateTime d = c.isAfter(debut) ? c : debut;
            LocalDateTime f = c.plus(CRENEAU).isBefore(fin) ? c.plus(CRENEAU) : fin;
            double part = secondes(d, f) / duree;
            if (part > 0) {
                creneaux.computeIfAbsent(c, k -> new HashMap<>()).merge(appareil, energie * part, Double::sum);
            }
        }
    }

    /**
     * Retourne le début du créneau de 5 minutes qui contient un instant.
     *
     * @param instant l'instant
     * @return par exemple 07:40 pour 07:43:20
     */
    public static LocalDateTime debutCreneau(LocalDateTime instant) {
        LocalDateTime heure = instant.truncatedTo(ChronoUnit.HOURS);
        return heure.plusMinutes(instant.getMinute() / 5 * 5);
    }

    private static double secondes(LocalDateTime debut, LocalDateTime fin) {
        return Duration.between(debut, fin).toNanos() / 1e9;
    }

    // Les créneaux qui commencent dans [debut, fin[ (le créneau qui contient « debut » compris).
    private Map<LocalDateTime, Map<Appareil, Double>> creneauxEntre(LocalDateTime debut, LocalDateTime fin) {
        LocalDateTime de = debut.isBefore(origine) ? debutCreneau(origine) : debutCreneau(debut);
        if (!fin.isAfter(de)) {
            return Map.of();
        }
        return creneaux.subMap(de, true, fin, false);
    }

    // ----- Lecture -----

    /**
     * Retourne les enregistrements horodatés d'une période, dans l'ordre chronologique.
     *
     * @param debut début de la période
     * @param fin   fin de la période (exclue)
     * @return une liste (copie)
     */
    public synchronized List<Enregistrement> enregistrements(LocalDateTime debut, LocalDateTime fin) {
        List<Enregistrement> liste = new ArrayList<>();
        creneauxEntre(debut, fin).forEach((c, parAppareil) ->
                parAppareil.forEach((a, kwh) -> liste.add(new Enregistrement(c, a, kwh))));
        return liste;
    }

    /**
     * Retourne l'énergie totale consommée sur une période.
     *
     * @param debut début de la période
     * @param fin   fin de la période (exclue)
     * @return l'énergie en kWh
     */
    public synchronized double energie(LocalDateTime debut, LocalDateTime fin) {
        return creneauxEntre(debut, fin).values().stream()
                .flatMap(m -> m.values().stream()).mapToDouble(Double::doubleValue).sum();
    }

    /**
     * Retourne la consommation de chaque appareil sur une période, du plus gourmand au moins
     * gourmand. Les appareils qui n'ont rien consommé n'y sont pas.
     *
     * @param debut début de la période
     * @param fin   fin de la période (exclue)
     * @return appareil → énergie en kWh, triée par énergie décroissante
     */
    public synchronized Map<Appareil, Double> parAppareil(LocalDateTime debut, LocalDateTime fin) {
        Map<Appareil, Double> totaux = new HashMap<>();
        creneauxEntre(debut, fin).values().forEach(m -> m.forEach((a, kwh) -> totaux.merge(a, kwh, Double::sum)));
        return trier(totaux);
    }

    /**
     * Retourne la consommation de chaque pièce sur une période, de la plus gourmande à la moins
     * gourmande.
     *
     * @param debut début de la période
     * @param fin   fin de la période (exclue)
     * @return nom de la pièce → énergie en kWh, triée par énergie décroissante
     */
    public synchronized Map<String, Double> parPiece(LocalDateTime debut, LocalDateTime fin) {
        Map<String, Double> totaux = new HashMap<>();
        parAppareil(debut, fin).forEach((a, kwh) ->
                totaux.merge(a.getPiece().map(Piece::getNom).orElse("Sans pièce"), kwh, Double::sum));
        return trier(totaux);
    }

    private static <K> Map<K, Double> trier(Map<K, Double> totaux) {
        Map<K, Double> trie = new LinkedHashMap<>();
        totaux.entrySet().stream()
                .sorted(Map.Entry.<K, Double>comparingByValue(Comparator.reverseOrder()))
                .forEach(e -> trie.put(e.getKey(), e.getValue()));
        return trie;
    }

    /**
     * Calcule la courbe de consommation d'une période (T7.2) : la puissance moyenne de la
     * maison sur chaque pas de temps. Les pas sans consommation valent 0.
     *
     * @param debut début de la période
     * @param fin   fin de la période (exclue)
     * @param pas   la largeur d'un point de la courbe (multiple de 5 minutes)
     * @return début du pas → puissance moyenne en kW, dans l'ordre chronologique
     */
    public synchronized NavigableMap<LocalDateTime, Double> courbe(LocalDateTime debut, LocalDateTime fin, Duration pas) {
        NavigableMap<LocalDateTime, Double> energies = new TreeMap<>();
        LocalDateTime de = debutCreneau(debut.isBefore(origine) ? origine : debut);
        for (LocalDateTime t = de; t.isBefore(fin); t = t.plus(pas)) {
            energies.put(t, 0.0);
        }
        creneauxEntre(debut, fin).forEach((c, m) -> {
            LocalDateTime point = energies.floorKey(c);
            if (point != null) {
                energies.merge(point, m.values().stream().mapToDouble(Double::doubleValue).sum(), Double::sum);
            }
        });
        // Moyenne sur la durée réellement écoulée : le dernier pas, encore en cours, n'est pas
        // complet (sinon la courbe chuterait artificiellement à la fin).
        energies.replaceAll((t, kwh) -> {
            LocalDateTime finPas = t.plus(pas).isBefore(fin) ? t.plus(pas) : fin;
            double heures = Math.max(60, Duration.between(t, finPas).toSeconds()) / 3600.0;
            return kwh / heures;
        });
        return energies;
    }

    /**
     * Choisit un pas de courbe pour qu'une période tienne en 72 points au plus.
     *
     * @param etendue la durée de la période
     * @return un pas entre 5 minutes et 1 jour
     */
    public static Duration pasPour(Duration etendue) {
        for (Duration pas : PAS) {
            if (etendue.toSeconds() / pas.toSeconds() <= POINTS_MAX) {
                return pas;
            }
        }
        return PAS.get(PAS.size() - 1);
    }

    /**
     * Calcule le coût de la consommation d'une période avec un tarif (T7.4, T7.5). Chaque
     * créneau est payé au prix de son heure : la même énergie coûte donc plus cher en heures
     * pleines qu'en heures creuses.
     *
     * @param debut début de la période
     * @param fin   fin de la période (exclue)
     * @param tarif le tarif à appliquer
     * @return le bilan, séparé en heures pleines et heures creuses
     */
    public synchronized BilanCout bilan(LocalDateTime debut, LocalDateTime fin, Tarif tarif) {
        double ePleines = 0;
        double cPleines = 0;
        double eCreuses = 0;
        double cCreuses = 0;
        for (Map.Entry<LocalDateTime, Map<Appareil, Double>> e : creneauxEntre(debut, fin).entrySet()) {
            double kwh = e.getValue().values().stream().mapToDouble(Double::doubleValue).sum();
            double cout = kwh * tarif.prixKwh(e.getKey());
            if (tarif.estHeureCreuse(e.getKey())) {
                eCreuses += kwh;
                cCreuses += cout;
            } else {
                ePleines += kwh;
                cPleines += cout;
            }
        }
        return new BilanCout(ePleines, cPleines, eCreuses, cCreuses);
    }

    /**
     * Retourne l'instant où l'historique a commencé.
     *
     * @return l'instant simulé de départ
     */
    public LocalDateTime getOrigine() {
        return origine;
    }

    /**
     * Retourne l'instant du dernier battement enregistré.
     *
     * @return l'instant simulé
     */
    public synchronized LocalDateTime getDernierInstant() {
        return dernierInstant;
    }

    /**
     * Retourne le nombre de créneaux de 5 minutes qui contiennent une consommation.
     *
     * @return le nombre de créneaux
     */
    public synchronized int nombreCreneaux() {
        return creneaux.size();
    }
}
