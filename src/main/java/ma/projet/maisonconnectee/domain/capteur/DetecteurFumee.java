package ma.projet.maisonconnectee.domain.capteur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Détecteur de fumée / gaz (T1.4).
 */
public class DetecteurFumee extends CapteurBinaire {

    /**
     * Crée un détecteur qui ne détecte rien au départ.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public DetecteurFumee(String nom, String piece) {
        super(nom, piece, TypeAppareil.DETECTEUR_FUMEE.getPuissanceParDefaut(),
                "FUMÉE DÉTECTÉE", "air sain");
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.DETECTEUR_FUMEE;
    }

    /**
     * Indique si de la fumée est détectée.
     *
     * @return {@code true} en cas de fumée
     */
    public boolean fumeeDetectee() {
        return getMesure();
    }
}
