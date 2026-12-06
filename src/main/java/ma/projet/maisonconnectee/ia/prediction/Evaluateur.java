package ma.projet.maisonconnectee.ia.prediction;

import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Predicteur;
import ma.projet.maisonconnectee.ia.SerieTemporelle;

/**
 * Mesure la précision d'un {@link Predicteur} sur des données déjà connues (T8.4).
 *
 * <p>Méthode classique de validation : on <b>cache</b> la fin de l'historique (par exemple la
 * dernière journée), on demande au modèle de la prédire à partir de ce qui précède, puis on
 * compare sa prédiction à ce qui s'est vraiment passé. Le modèle n'a jamais vu les valeurs qu'on
 * lui demande de prédire : l'erreur mesurée est donc honnête.
 */
public final class Evaluateur {

    private Evaluateur() {
        // Classe utilitaire.
    }

    /**
     * Teste un modèle sur la fin d'une série.
     *
     * @param predicteur le modèle à tester
     * @param serie      l'historique complet
     * @param horizon    le nombre de points cachés puis prédits (par exemple 24 h)
     * @return les erreurs du modèle sur ces points
     * @throws AnalyseImpossibleException si la série est trop courte pour cacher {@code horizon}
     *                                    points et garder assez de données d'apprentissage
     */
    public static Metriques tester(Predicteur predicteur, SerieTemporelle serie, int horizon) {
        if (serie.taille() <= horizon) {
            throw new AnalyseImpossibleException("Pas assez d'historique pour tester le modèle : il faut plus de "
                    + horizon + " points (" + serie.taille() + " disponibles).");
        }
        SerieTemporelle apprentissage = serie.sansLesDerniers(horizon);
        SerieTemporelle reel = serie.derniers(horizon);
        SerieTemporelle prevu = predicteur.predire(apprentissage, horizon);
        return Metriques.comparer(reel, prevu);
    }
}
