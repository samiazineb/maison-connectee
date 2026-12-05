package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Thermostat : fixe la température souhaitée d'une pièce, entre 5 et 30 °C (T1.3).
 * Il consomme très peu ; ce sont le chauffage et le climatiseur qui consomment.
 */
public class Thermostat extends ActionneurReglable {

    /** Consigne proposée à la création. */
    public static final double CONSIGNE_PAR_DEFAUT = 21;

    /**
     * Crée un thermostat éteint, réglé à {@value #CONSIGNE_PAR_DEFAUT} °C.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Thermostat(String nom, String piece) {
        super(nom, piece, TypeAppareil.THERMOSTAT.getPuissanceParDefaut(), 5, 30, CONSIGNE_PAR_DEFAUT);
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.THERMOSTAT;
    }
}
