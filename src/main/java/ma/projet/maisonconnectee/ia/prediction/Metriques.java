package ma.projet.maisonconnectee.ia.prediction;

import ma.projet.maisonconnectee.ia.SerieTemporelle;

/**
 * Les erreurs d'une prédiction comparée à la réalité (T8.4).
 *
 * <ul>
 *   <li><b>MAE</b> (erreur absolue moyenne) : de combien le modèle se trompe en moyenne, à chaque
 *       heure, dans un sens ou dans l'autre ;</li>
 *   <li><b>RMSE</b> (racine de l'erreur quadratique moyenne) : pareil, mais les grosses erreurs
 *       comptent davantage. RMSE ≥ MAE ; un grand écart entre les deux signale quelques heures
 *       très mal prédites.</li>
 * </ul>
 * Les deux s'expriment dans l'unité de la série (ici des kWh par heure) : plus c'est petit,
 * meilleur est le modèle.
 *
 * @param mae          erreur absolue moyenne
 * @param rmse         racine de l'erreur quadratique moyenne
 * @param totalReel    somme des valeurs réelles (par exemple les kWh de la journée testée)
 * @param totalPrevu   somme des valeurs prédites
 * @param nombrePoints nombre de points comparés
 */
public record Metriques(double mae, double rmse, double totalReel, double totalPrevu, int nombrePoints) {

    /**
     * Compare une prédiction à la réalité, point par point.
     *
     * @param reel  les valeurs réelles
     * @param prevu les valeurs prédites, autant que de valeurs réelles
     * @return les métriques
     * @throws IllegalArgumentException si les séries sont vides ou de tailles différentes
     */
    public static Metriques comparer(SerieTemporelle reel, SerieTemporelle prevu) {
        if (reel.estVide() || reel.taille() != prevu.taille()) {
            throw new IllegalArgumentException("Il faut deux séries non vides de même taille : "
                    + reel.taille() + " et " + prevu.taille());
        }
        double sommeAbs = 0;
        double sommeCarres = 0;
        for (int i = 0; i < reel.taille(); i++) {
            double erreur = prevu.valeur(i) - reel.valeur(i);
            sommeAbs += Math.abs(erreur);
            sommeCarres += erreur * erreur;
        }
        int n = reel.taille();
        return new Metriques(sommeAbs / n, Math.sqrt(sommeCarres / n), reel.total(), prevu.total(), n);
    }

    /**
     * Retourne l'erreur relative sur le total : un total prévu de 9 kWh pour 10 kWh réels donne -10 %.
     *
     * @return (prévu − réel) / réel, ou {@code NaN} si le total réel est nul
     */
    public double erreurTotalRelative() {
        return totalReel == 0 ? Double.NaN : (totalPrevu - totalReel) / totalReel;
    }
}
