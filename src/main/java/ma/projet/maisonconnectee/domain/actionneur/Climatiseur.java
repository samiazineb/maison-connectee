package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Climatiseur : refroidit une pièce vers une consigne entre 16 et 30 °C (T1.3).
 */
public class Climatiseur extends ActionneurReglable {

    /** Consigne proposée à la création. */
    public static final double CONSIGNE_PAR_DEFAUT = 24;

    /**
     * Crée un climatiseur éteint, réglé à {@value #CONSIGNE_PAR_DEFAUT} °C.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Climatiseur(String nom, String piece) {
        super(nom, piece, TypeAppareil.CLIMATISEUR.getPuissanceParDefaut(), 16, 30, CONSIGNE_PAR_DEFAUT);
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CLIMATISEUR;
    }
}
