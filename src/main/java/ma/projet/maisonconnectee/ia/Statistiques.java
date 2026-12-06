package ma.projet.maisonconnectee.ia;

import java.util.Arrays;

/**
 * Petites fonctions de statistique utilisées par les modèles d'IA (T8.3, T8.4) : moyenne,
 * écart-type, médiane et quartiles.
 *
 * <p>Elles sont écrites à la main (quelques lignes chacune) pour qu'on voie exactement ce qui
 * est calculé, sans bibliothèque externe.
 */
public final class Statistiques {

    private Statistiques() {
        // Classe utilitaire.
    }

    /**
     * Calcule la moyenne.
     *
     * @param valeurs au moins une valeur
     * @return la moyenne arithmétique
     * @throws IllegalArgumentException si le tableau est vide
     */
    public static double moyenne(double[] valeurs) {
        verifierNonVide(valeurs);
        double somme = 0;
        for (double v : valeurs) {
            somme += v;
        }
        return somme / valeurs.length;
    }

    /**
     * Calcule l'écart-type (de population) : la dispersion moyenne autour de la moyenne.
     *
     * @param valeurs au moins une valeur
     * @return l'écart-type, 0 si toutes les valeurs sont égales
     * @throws IllegalArgumentException si le tableau est vide
     */
    public static double ecartType(double[] valeurs) {
        double m = moyenne(valeurs);
        double somme = 0;
        for (double v : valeurs) {
            somme += (v - m) * (v - m);
        }
        return Math.sqrt(somme / valeurs.length);
    }

    /**
     * Calcule la médiane : la valeur du milieu, insensible aux valeurs extrêmes.
     *
     * @param valeurs au moins une valeur
     * @return la médiane
     * @throws IllegalArgumentException si le tableau est vide
     */
    public static double mediane(double[] valeurs) {
        return quantile(valeurs, 0.5);
    }

    /**
     * Calcule un quantile par interpolation linéaire entre les valeurs triées. Par exemple, le
     * quartile Q1 (q = 0.25) est la valeur sous laquelle se trouve un quart des données.
     *
     * @param valeurs au moins une valeur
     * @param q       la proportion, entre 0 et 1
     * @return le quantile
     * @throws IllegalArgumentException si le tableau est vide ou si q n'est pas entre 0 et 1
     */
    public static double quantile(double[] valeurs, double q) {
        verifierNonVide(valeurs);
        if (q < 0 || q > 1) {
            throw new IllegalArgumentException("La proportion doit être entre 0 et 1 : " + q);
        }
        double[] tri = valeurs.clone();
        Arrays.sort(tri);
        double position = q * (tri.length - 1);
        int bas = (int) Math.floor(position);
        int haut = (int) Math.ceil(position);
        return tri[bas] + (position - bas) * (tri[haut] - tri[bas]);
    }

    private static void verifierNonVide(double[] valeurs) {
        if (valeurs.length == 0) {
            throw new IllegalArgumentException("Il faut au moins une valeur");
        }
    }
}
