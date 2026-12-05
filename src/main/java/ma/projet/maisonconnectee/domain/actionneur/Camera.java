package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Caméra de surveillance : allumée, elle filme (T1.3).
 */
public class Camera extends Actionneur {

    /**
     * Crée une caméra éteinte.
     *
     * @param nom   nom affiché
     */
    public Camera(String nom) {
        super(nom, TypeAppareil.CAMERA.getPuissanceParDefaut());
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CAMERA;
    }

    @Override
    protected String details() {
        return estAllume() ? "enregistre" : "";
    }
}
