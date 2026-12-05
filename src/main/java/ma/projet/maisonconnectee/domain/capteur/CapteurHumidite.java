package ma.projet.maisonconnectee.domain.capteur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Capteur d'humidité relative de l'air, de 0 à 100 % (T1.4).
 */
public class CapteurHumidite extends CapteurNumerique {

    /**
     * Crée un capteur qui mesure 50 % au départ.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public CapteurHumidite(String nom, String piece) {
        super(nom, piece, TypeAppareil.CAPTEUR_HUMIDITE.getPuissanceParDefaut(),
                0, 100, "%", 0, 50);
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CAPTEUR_HUMIDITE;
    }
}
