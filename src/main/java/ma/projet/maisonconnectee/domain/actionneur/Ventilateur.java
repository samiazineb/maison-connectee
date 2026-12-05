package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Variable;

/**
 * Ventilateur à vitesse réglable de 0 à 100 % (T1.3).
 * Comme la {@link LampeVariable}, sa consommation suit sa vitesse.
 */
public class Ventilateur extends Actionneur implements Variable {

    private int vitesse = 50;

    /**
     * Crée un ventilateur éteint, réglé à 50 %.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Ventilateur(String nom, String piece) {
        super(nom, piece, TypeAppareil.VENTILATEUR.getPuissanceParDefaut());
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.VENTILATEUR;
    }

    /**
     * Retourne la vitesse du ventilateur.
     *
     * @return la vitesse en %, de 0 à 100
     */
    @Override
    public int getNiveau() {
        return vitesse;
    }

    /**
     * Change la vitesse du ventilateur.
     *
     * @param niveau la vitesse en %, de 0 à 100
     */
    @Override
    public void setNiveau(int niveau) {
        this.vitesse = Variable.verifierNiveau(niveau);
    }

    @Override
    public double getPuissanceActuelle() {
        return super.getPuissanceActuelle() * vitesse / NIVEAU_MAX;
    }

    @Override
    protected String details() {
        return "vitesse " + vitesse + " %";
    }
}
