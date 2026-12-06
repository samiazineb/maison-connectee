package ma.projet.maisonconnectee.ia;

/**
 * Un modèle qui prédit la suite d'une série temporelle, par exemple la consommation des
 * prochaines heures (T8.1, T8.4).
 *
 * <p>Pattern <b>Strategy</b> : l'application demande « quelle sera la consommation de demain ? »
 * sans savoir comment la réponse est calculée. On peut donc changer de modèle (moyenne mobile,
 * régression, choix automatique...) sans toucher au reste du programme, même pendant que
 * l'application tourne (liste de choix de l'écran « Analyses IA »).
 *
 * <p><b>Local ou distant :</b> l'entrée et la sortie sont des {@link SerieTemporelle}, de simples
 * données. Un modèle entraîné en Python et servi en REST (phase 12) s'écrira comme une classe
 * {@code PredicteurDistant implements Predicteur} qui envoie la série et lit la réponse : il
 * prendra la place d'un modèle local sans que rien d'autre ne change.
 */
public interface Predicteur extends ModeleIA {

    /**
     * Prédit les valeurs qui suivent une série.
     *
     * @param historique les valeurs passées, au pas régulier
     * @param horizon    le nombre de points à prédire (strictement positif)
     * @return une série de {@code horizon} points, au même pas, qui commence à
     *         {@code historique.fin()} ; les valeurs ne sont jamais négatives
     * @throws AnalyseImpossibleException si l'historique est trop court pour ce modèle (ou si un
     *                                    modèle distant ne répond pas)
     * @throws IllegalArgumentException   si l'horizon n'est pas strictement positif
     */
    SerieTemporelle predire(SerieTemporelle historique, int horizon);
}
