package ma.projet.maisonconnectee.ia.prediction;

/**
 * Le modèle le plus simple : demain ressemblera à aujourd'hui, heure par heure (T8.4).
 *
 * <p>On l'appelle modèle « naïf » ou modèle de référence : un modèle plus élaboré n'a d'intérêt
 * que s'il se trompe <b>moins</b> que lui. C'est une moyenne mobile sur un seul jour, d'où
 * l'héritage de {@link PredicteurMoyenneMobile}.
 */
public class PredicteurNaif extends PredicteurMoyenneMobile {

    /** Crée le modèle. */
    public PredicteurNaif() {
        super(1);
    }

    @Override
    public String getNom() {
        return "Comme la veille (naïf)";
    }

    @Override
    public String decrire() {
        return "Chaque heure vaudra la même heure la veille : le modèle de référence, que les autres doivent battre.";
    }
}
