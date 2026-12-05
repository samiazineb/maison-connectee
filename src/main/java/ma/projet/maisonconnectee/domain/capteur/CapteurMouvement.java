package ma.projet.maisonconnectee.domain.capteur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Capteur de mouvement (détecteur de présence) (T1.4).
 *
 * <p>C'est lui qui déclenchera la règle d'exemple du projet : « mouvement la nuit dans le
 * couloir → allumer la lampe du couloir » (phase 6).
 */
public class CapteurMouvement extends CapteurBinaire {

    /**
     * Crée un capteur qui ne détecte rien au départ.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public CapteurMouvement(String nom, String piece) {
        super(nom, piece, TypeAppareil.CAPTEUR_MOUVEMENT.getPuissanceParDefaut(),
                "mouvement détecté", "aucun mouvement");
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CAPTEUR_MOUVEMENT;
    }

    /**
     * Indique si un mouvement est détecté (nom plus parlant que {@code getMesure()}).
     *
     * @return {@code true} si quelqu'un bouge dans la pièce
     */
    public boolean mouvementDetecte() {
        return getMesure();
    }
}
