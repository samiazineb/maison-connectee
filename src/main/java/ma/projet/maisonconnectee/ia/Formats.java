package ma.projet.maisonconnectee.ia;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Mise en forme des nombres et des durées dans les textes de l'IA (T8.2 à T8.5) : « 1.25 kWh »,
 * « 3.40 MAD », « 1 h 30 »...
 *
 * <p>Les nombres utilisent le point décimal, comme le reste de l'application.
 */
public final class Formats {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter JOUR_HEURE = DateTimeFormatter.ofPattern("EEE d MMM HH'h'", Locale.FRENCH);
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH);

    private Formats() {
        // Classe utilitaire.
    }

    /**
     * Met en forme une énergie.
     *
     * @param kwh l'énergie en kWh
     * @return par exemple « 1.25 kWh », ou « 0.004 kWh » pour une très petite valeur
     */
    public static String kwh(double kwh) {
        return String.format(Locale.ROOT, Math.abs(kwh) < 0.1 && kwh != 0 ? "%.3f kWh" : "%.2f kWh", kwh);
    }

    /**
     * Met en forme un montant.
     *
     * @param mad le montant en dirhams
     * @return par exemple « 3.40 MAD »
     */
    public static String mad(double mad) {
        return String.format(Locale.ROOT, "%.2f MAD", mad);
    }

    /**
     * Met en forme une puissance.
     *
     * @param watts la puissance en watts
     * @return par exemple « 10 W » ou « 1.5 kW »
     */
    public static String puissance(double watts) {
        if (watts >= 1000) {
            String kw = String.format(Locale.ROOT, "%.2f", watts / 1000).replaceAll("\\.?0+$", "");
            return kw + " kW";
        }
        return String.format(Locale.ROOT, "%.0f W", watts);
    }

    /**
     * Met en forme une proportion en pourcentage.
     *
     * @param proportion entre 0 et 1
     * @return par exemple « 94 % »
     */
    public static String pourcentage(double proportion) {
        return String.format(Locale.ROOT, "%.0f %%", proportion * 100);
    }

    /**
     * Met en forme un nombre d'heures.
     *
     * @param heures un nombre d'heures (décimal)
     * @return par exemple « 1 h 30 » ou « 45 min »
     */
    public static String heures(double heures) {
        return duree(Duration.ofMinutes(Math.round(heures * 60)));
    }

    /**
     * Met en forme une durée, arrondie à la minute. Jusqu'à 2 jours, on compte en heures
     * (« 24 h » se lit mieux que « 1 j »).
     *
     * @param duree la durée
     * @return par exemple « 45 min », « 2 h », « 1 h 30 », « 36 h » ou « 3 j 4 h »
     */
    public static String duree(Duration duree) {
        long minutes = Math.max(0, duree.toMinutes());
        if (minutes < 60) {
            return minutes + " min";
        }
        long heures = minutes / 60;
        if (heures >= 48) {
            long jours = heures / 24;
            long reste = heures % 24;
            return reste == 0 ? jours + " j" : jours + " j " + reste + " h";
        }
        long resteMinutes = minutes % 60;
        return resteMinutes == 0 ? heures + " h" : String.format(Locale.ROOT, "%d h %02d", heures, resteMinutes);
    }

    /**
     * Met en forme une heure de la journée.
     *
     * @param instant l'instant
     * @return par exemple « 14:05 »
     */
    public static String heure(LocalDateTime instant) {
        return instant.format(HEURE);
    }

    /**
     * Met en forme un jour et une heure, de façon courte.
     *
     * @param instant l'instant
     * @return par exemple « lun. 7 déc. 14h »
     */
    public static String jourHeure(LocalDateTime instant) {
        return instant.format(JOUR_HEURE);
    }

    /**
     * Met en forme un jour, en toutes lettres.
     *
     * @param instant un instant du jour voulu
     * @return par exemple « lundi 7 décembre »
     */
    public static String jour(LocalDateTime instant) {
        return instant.format(JOUR);
    }
}
