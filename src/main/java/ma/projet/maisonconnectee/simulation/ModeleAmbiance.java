package ma.projet.maisonconnectee.simulation;

import java.time.LocalDateTime;

/**
 * Modèle d'ambiance extérieure réaliste (T2.4).
 *
 * Pour un instant donné, il fournit des valeurs plausibles qui suivent le cycle
 * jour/nuit : température, humidité, luminosité, et probabilité de présence.
 * La simulation s'en sert pour alimenter les capteurs de façon crédible
 * (nuit froide et sombre, après-midi chaud et lumineux...).
 */
public class ModeleAmbiance {

    // --- Température : froide la nuit, chaude l'après-midi ---
    private static final double TEMP_MOYENNE = 16;     // °C
    private static final double TEMP_AMPLITUDE = 8;    // écart autour de la moyenne
    private static final int HEURE_PLUS_CHAUDE = 15;   // pic de chaleur vers 15h

    // --- Luminosité (lux) ---
    private static final double LUX_MIDI = 100_000;    // plein soleil à midi
    private static final int LEVER = 7;                // ~7h
    private static final int COUCHER = 19;             // ~19h

    /** Température extérieure (°C) à l'instant donné : courbe sinusoïdale sur 24h. */
    public double temperatureExterieure(LocalDateTime instant) {
        double h = heureDecimale(instant);
        double angle = 2 * Math.PI * (h - HEURE_PLUS_CHAUDE) / 24.0;
        return TEMP_MOYENNE + TEMP_AMPLITUDE * Math.cos(angle);
    }

    /** Humidité relative (%) : grossièrement l'inverse de la température. */
    public double humidite(LocalDateTime instant) {
        double t = temperatureExterieure(instant);
        return borne(90 - 2.0 * t, 20, 95);
    }

    /** Luminosité extérieure (lux) : nulle la nuit, maximale à midi (courbe en cloche). */
    public double luminosite(LocalDateTime instant) {
        double h = heureDecimale(instant);
        if (h < LEVER || h > COUCHER) {
            return 0;
        }
        double fraction = (h - LEVER) / (double) (COUCHER - LEVER); // 0 au lever, 1 au coucher
        return LUX_MIDI * Math.sin(Math.PI * fraction);
    }

    /**
     * Probabilité (0..1) qu'il y ait du mouvement dans la maison à cet instant.
     * Élevée le matin et le soir, faible la nuit et en pleine journée.
     */
    public double probabiliteMouvement(LocalDateTime instant) {
        int h = instant.getHour();
        if (h >= 23 || h < 6) {
            return 0.02;   // nuit : on dort
        }
        if (h >= 7 && h < 9) {
            return 0.6;    // matin : on se prépare
        }
        if (h >= 18 && h < 23) {
            return 0.7;    // soirée : à la maison
        }
        if (h >= 9 && h < 18) {
            return 0.15;   // journée : souvent dehors
        }
        return 0.3;        // heures intermédiaires
    }

    private static double heureDecimale(LocalDateTime instant) {
        return instant.getHour() + instant.getMinute() / 60.0;
    }

    private static double borne(double valeur, double min, double max) {
        return Math.max(min, Math.min(max, valeur));
    }
}
