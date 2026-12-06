package ma.projet.maisonconnectee.ia.prediction;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Predicteur;
import ma.projet.maisonconnectee.ia.SerieTemporelle;

/**
 * Prédit la consommation par une <b>régression linéaire</b> (T8.4).
 *
 * <p>Le modèle suppose que la consommation à l'instant t s'écrit
 * <pre>
 *   conso(t) = b0 + b1·t + Σ [ ak·sin(2πk·h/24) + ck·cos(2πk·h/24) ]   (k = 1..4)
 * </pre>
 * où h est l'heure de la journée. Le terme {@code b1·t} est la <b>tendance</b> (la maison
 * consomme de plus en plus, ou de moins en moins) ; les sinus et cosinus dessinent le <b>cycle de
 * 24 h</b> (plus il y a d'harmoniques, plus la forme de la journée peut être précise).
 *
 * <p>Les coefficients sont choisis par la méthode des <b>moindres carrés</b> : ceux qui rendent la
 * somme des erreurs au carré la plus petite possible sur l'historique. On résout pour cela les
 * « équations normales » (AᵀA)·b = Aᵀy par la méthode de Gauss. Une toute petite régularisation
 * (ridge) évite un système impossible à résoudre quand il y a peu de données.
 */
public class PredicteurRegression implements Predicteur {

    private static final int HARMONIQUES = 4;
    private static final double RIDGE = 1e-3;

    /** Crée le modèle (il n'a pas de réglage : il apprend ses coefficients à chaque prédiction). */
    public PredicteurRegression() {
        // Rien à préparer.
    }

    @Override
    public String getNom() {
        return "Régression linéaire";
    }

    @Override
    public String decrire() {
        return "Moindres carrés sur une tendance et un cycle de 24 h (" + HARMONIQUES
                + " harmoniques sinus/cosinus), prolongés dans le futur.";
    }

    /**
     * {@inheritDoc}
     *
     * <p>Il faut au moins une journée d'historique. La tendance n'est estimée qu'à partir de
     * trois jours : sur moins de temps, elle prolongerait surtout le hasard.
     */
    @Override
    public SerieTemporelle predire(SerieTemporelle historique, int horizon) {
        Verifications.horizon(horizon);
        int parJour = historique.pointsParJour();
        Verifications.historique(historique, parJour);
        int n = historique.taille();
        boolean avecTendance = n >= 3 * parJour;
        int p = nombreVariables(avecTendance);

        // Équations normales : (AᵀA)·b = Aᵀy, accumulées ligne par ligne.
        double[][] ata = new double[p][p];
        double[] aty = new double[p];
        for (int i = 0; i < n; i++) {
            double[] x = variables(i, historique.instant(i), parJour, avecTendance);
            double y = historique.valeur(i);
            for (int a = 0; a < p; a++) {
                aty[a] += x[a] * y;
                for (int b = 0; b < p; b++) {
                    ata[a][b] += x[a] * x[b];
                }
            }
        }
        for (int d = 1; d < p; d++) {
            ata[d][d] += RIDGE; // pas sur la constante b0
        }
        double[] coefficients = resoudre(ata, aty);

        double[] prevu = new double[horizon];
        LocalDateTime instant = historique.fin();
        for (int k = 0; k < horizon; k++) {
            double[] x = variables(n + k, instant, parJour, avecTendance);
            double valeur = 0;
            for (int a = 0; a < p; a++) {
                valeur += coefficients[a] * x[a];
            }
            prevu[k] = Math.max(0, valeur); // une consommation n'est jamais négative
            instant = instant.plus(historique.pas());
        }
        return SerieTemporelle.depuis(historique.fin(), historique.pas(), prevu);
    }

    private static int nombreVariables(boolean avecTendance) {
        return 1 + (avecTendance ? 1 : 0) + 2 * HARMONIQUES;
    }

    // Les variables explicatives d'un point : constante, tendance (en jours), puis le cycle de 24 h.
    private static double[] variables(int indice, LocalDateTime instant, int parJour, boolean avecTendance) {
        double[] x = new double[nombreVariables(avecTendance)];
        int i = 0;
        x[i++] = 1;
        if (avecTendance) {
            x[i++] = indice / (double) parJour;
        }
        double heure = instant.getHour() + instant.getMinute() / 60.0;
        for (int k = 1; k <= HARMONIQUES; k++) {
            double angle = 2 * Math.PI * k * heure / 24;
            x[i++] = Math.sin(angle);
            x[i++] = Math.cos(angle);
        }
        return x;
    }

    /**
     * Résout le système linéaire a·x = b par la méthode de Gauss avec choix du pivot (on échange
     * les lignes pour diviser par le plus grand coefficient possible, ce qui limite les erreurs
     * d'arrondi). Les tableaux reçus sont modifiés.
     *
     * @param a la matrice carrée du système
     * @param b le second membre
     * @return la solution x
     * @throws AnalyseImpossibleException si le système n'a pas de solution unique
     */
    static double[] resoudre(double[][] a, double[] b) {
        int n = b.length;
        for (int col = 0; col < n; col++) {
            int pivot = col;
            for (int ligne = col + 1; ligne < n; ligne++) {
                if (Math.abs(a[ligne][col]) > Math.abs(a[pivot][col])) {
                    pivot = ligne;
                }
            }
            if (Math.abs(a[pivot][col]) < 1e-12) {
                throw new AnalyseImpossibleException("Régression impossible : pas assez de données variées.");
            }
            double[] tmp = a[col];
            a[col] = a[pivot];
            a[pivot] = tmp;
            double t = b[col];
            b[col] = b[pivot];
            b[pivot] = t;
            for (int ligne = col + 1; ligne < n; ligne++) {
                double facteur = a[ligne][col] / a[col][col];
                b[ligne] -= facteur * b[col];
                for (int c = col; c < n; c++) {
                    a[ligne][c] -= facteur * a[col][c];
                }
            }
        }
        double[] x = new double[n];
        for (int ligne = n - 1; ligne >= 0; ligne--) {
            double somme = b[ligne];
            for (int c = ligne + 1; c < n; c++) {
                somme -= a[ligne][c] * x[c];
            }
            x[ligne] = somme / a[ligne][ligne];
        }
        return x;
    }

    @Override
    public String toString() {
        return getNom();
    }
}
