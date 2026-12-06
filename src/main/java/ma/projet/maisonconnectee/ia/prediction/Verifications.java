package ma.projet.maisonconnectee.ia.prediction;

import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Formats;
import ma.projet.maisonconnectee.ia.SerieTemporelle;

/** Vérifications communes aux prédicteurs du package (visibilité package). */
final class Verifications {

    private Verifications() {
        // Classe utilitaire.
    }

    /**
     * Vérifie qu'on demande au moins un point.
     *
     * @param horizon le nombre de points à prédire
     * @throws IllegalArgumentException si l'horizon n'est pas strictement positif
     */
    static void horizon(int horizon) {
        if (horizon <= 0) {
            throw new IllegalArgumentException("L'horizon doit être strictement positif : " + horizon);
        }
    }

    /**
     * Vérifie que l'historique a assez de points.
     *
     * @param historique la série reçue
     * @param minimum    le nombre de points nécessaires
     * @throws AnalyseImpossibleException s'il en manque, avec un message lisible
     */
    static void historique(SerieTemporelle historique, int minimum) {
        if (historique.taille() < minimum) {
            throw new AnalyseImpossibleException("Il faut au moins "
                    + Formats.duree(historique.pas().multipliedBy(minimum)) + " d'historique pour prédire ("
                    + Formats.duree(historique.pas().multipliedBy(historique.taille())) + " disponibles).");
        }
    }
}
