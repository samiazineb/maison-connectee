package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Variable;

/**
 * Lampe à variateur : une {@link Lampe} dont on règle l'intensité de 0 à 100 % (T1.3).
 *
 * <p>Exemple d'<b>héritage</b> à deux niveaux : une lampe à variateur <i>est une</i> lampe,
 * elle reçoit donc tout son comportement et ajoute la capacité {@link Variable}.
 * Elle <b>redéfinit</b> ({@code @Override}) deux méthodes : son type, et sa puissance,
 * qui dépend de l'intensité (une lampe à 50 % consomme moitié moins).
 */
public class LampeVariable extends Lampe implements Variable {

    private int niveau = NIVEAU_MAX;

    /**
     * Crée une lampe à variateur éteinte, réglée à 100 %.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public LampeVariable(String nom, String piece) {
        super(nom, piece, TypeAppareil.LAMPE_VARIABLE.getPuissanceParDefaut());
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.LAMPE_VARIABLE;
    }

    @Override
    public int getNiveau() {
        return niveau;
    }

    @Override
    public void setNiveau(int niveau) {
        this.niveau = Variable.verifierNiveau(niveau);
    }

    @Override
    public double getPuissanceActuelle() {
        return super.getPuissanceActuelle() * niveau / NIVEAU_MAX;
    }

    @Override
    protected String details() {
        return "intensité " + niveau + " %";
    }
}
