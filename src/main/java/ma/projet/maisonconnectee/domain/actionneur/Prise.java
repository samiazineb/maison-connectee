package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Prise connectée : coupe ou rétablit le courant d'un appareil branché dessus (T1.3).
 */
public class Prise extends Actionneur {

    /**
     * Crée une prise éteinte (courant coupé).
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Prise(String nom, String piece) {
        super(nom, piece, TypeAppareil.PRISE.getPuissanceParDefaut());
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.PRISE;
    }
}
