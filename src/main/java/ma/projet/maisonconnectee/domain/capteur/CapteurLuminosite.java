package ma.projet.maisonconnectee.domain.capteur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Capteur de luminosité, en lux (T1.4).
 *
 * <p>Repères : nuit noire ≈ 0 lux, pièce éclairée ≈ 300 lux, plein soleil ≈ 100 000 lux.
 */
public class CapteurLuminosite extends CapteurNumerique {

    /**
     * Crée un capteur qui mesure 300 lux (pièce éclairée) au départ.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public CapteurLuminosite(String nom, String piece) {
        super(nom, piece, TypeAppareil.CAPTEUR_LUMINOSITE.getPuissanceParDefaut(),
                0, 120_000, "lux", 0, 300);
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CAPTEUR_LUMINOSITE;
    }
}
