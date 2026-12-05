package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Chauffage (radiateur électrique) : chauffe une pièce vers une consigne entre 5 et 30 °C (T1.3).
 */
public class Chauffage extends ActionneurReglable {

    /** Consigne proposée à la création. */
    public static final double CONSIGNE_PAR_DEFAUT = 20;

    /**
     * Crée un chauffage éteint, réglé à {@value #CONSIGNE_PAR_DEFAUT} °C.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Chauffage(String nom, String piece) {
        super(nom, piece, TypeAppareil.CHAUFFAGE.getPuissanceParDefaut(), 5, 30, CONSIGNE_PAR_DEFAUT);
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CHAUFFAGE;
    }
}
