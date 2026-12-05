package ma.projet.maisonconnectee.domain.capteur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Capteur de température, de -30 à 60 °C (T1.4).
 */
public class CapteurTemperature extends CapteurNumerique {

    /**
     * Crée un capteur qui mesure 20 °C au départ.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public CapteurTemperature(String nom, String piece) {
        super(nom, piece, TypeAppareil.CAPTEUR_TEMPERATURE.getPuissanceParDefaut(),
                -30, 60, "°C", 1, 20);
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CAPTEUR_TEMPERATURE;
    }
}
