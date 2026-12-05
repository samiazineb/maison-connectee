package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Variable;

/**
 * Volet roulant motorisé (T1.3).
 *
 * <p>Un volet ne s'allume pas : il s'ouvre plus ou moins. Il hérite donc directement
 * d'{@link Appareil} (et non d'{@link Actionneur}) et implémente seulement {@link Variable} :
 * son niveau est le pourcentage d'ouverture (0 = fermé, 100 = ouvert). On ne lui impose pas
 * une capacité qui n'a pas de sens pour lui (principe de ségrégation des interfaces, SOLID).
 *
 * <p>Son moteur ne tourne que quelques secondes à chaque mouvement : on considère sa
 * consommation comme négligeable, il reste donc dans l'état « éteint » (au repos).
 */
public class Volet extends Appareil implements Variable {

    private int ouverture = NIVEAU_MAX;

    /**
     * Crée un volet ouvert.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Volet(String nom, String piece) {
        super(nom, piece, TypeAppareil.VOLET.getPuissanceParDefaut());
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.VOLET;
    }

    /**
     * Retourne le pourcentage d'ouverture.
     *
     * @return de 0 (fermé) à 100 (ouvert)
     */
    @Override
    public int getNiveau() {
        return ouverture;
    }

    /**
     * Positionne le volet.
     *
     * @param niveau pourcentage d'ouverture, de 0 (fermé) à 100 (ouvert)
     */
    @Override
    public void setNiveau(int niveau) {
        this.ouverture = Variable.verifierNiveau(niveau);
    }

    /** Ouvre complètement le volet. */
    public void ouvrir() {
        setNiveau(NIVEAU_MAX);
    }

    /** Ferme complètement le volet. */
    public void fermer() {
        setNiveau(NIVEAU_MIN);
    }

    /**
     * Indique si le volet est complètement fermé.
     *
     * @return {@code true} si l'ouverture vaut 0 %
     */
    public boolean estFerme() {
        return ouverture == NIVEAU_MIN;
    }

    @Override
    protected String details() {
        return switch (ouverture) {
            case NIVEAU_MIN -> "fermé";
            case NIVEAU_MAX -> "ouvert";
            default -> "ouvert à " + ouverture + " %";
        };
    }
}
