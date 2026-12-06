package ma.projet.maisonconnectee.ui.composant;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Icône (symbole) affichée pour chaque type d'appareil (T3.2).
 *
 * <p>Ce choix d'affichage reste dans la couche interface : le domaine n'a pas à savoir à quoi
 * ressemble un appareil à l'écran. Les symboles ont été choisis parmi ceux que JavaFX affiche
 * correctement sous Windows.
 */
public final class Icones {

    private Icones() {
        // Classe utilitaire.
    }

    /**
     * Retourne le symbole d'un type d'appareil.
     *
     * @param type le type d'appareil
     * @return un symbole d'un ou deux caractères
     */
    public static String de(TypeAppareil type) {
        return switch (type) {
            case LAMPE, LAMPE_VARIABLE -> "💡";
            case THERMOSTAT, CAPTEUR_TEMPERATURE -> "🌡";
            case CLIMATISEUR -> "❄";
            case CHAUFFAGE -> "🔥";
            case VOLET -> "☰";
            case PRISE -> "🔌";
            case SERRURE -> "🔒";
            case CAMERA -> "📷";
            case VENTILATEUR -> "🌀";
            case ALARME -> "🚨";
            case CAPTEUR_HUMIDITE -> "💧";
            case CAPTEUR_LUMINOSITE -> "☀";
            case CAPTEUR_MOUVEMENT -> "🏃";
            case CAPTEUR_OUVERTURE -> "🚪";
            case DETECTEUR_FUMEE -> "💨";
        };
    }
}
