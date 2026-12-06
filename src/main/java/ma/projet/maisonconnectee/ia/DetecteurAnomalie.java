package ma.projet.maisonconnectee.ia;

import java.util.List;

/**
 * Un modèle qui repère les pics anormaux d'une série temporelle, par exemple une heure où la
 * maison a consommé bien plus que d'habitude (T8.1, T8.3).
 *
 * <p>Pattern <b>Strategy</b> : l'écran des analyses affiche les anomalies sans savoir quelle
 * méthode statistique les a trouvées (score-Z, écart interquartile... ou un modèle distant).
 * Comme pour le {@link Predicteur}, l'entrée est une simple {@link SerieTemporelle} et la sortie
 * une liste de données ({@link Anomalie}) : un détecteur distant peut remplacer un détecteur local.
 */
public interface DetecteurAnomalie extends ModeleIA {

    /**
     * Cherche les pics anormaux d'une série.
     *
     * @param serie la série à analyser
     * @return les anomalies, dans l'ordre chronologique ; une liste vide si tout est normal
     * @throws AnalyseImpossibleException si la série est trop courte pour savoir ce qui est
     *                                    « normal » (ou si un modèle distant ne répond pas)
     */
    List<Anomalie> detecter(SerieTemporelle serie);
}
