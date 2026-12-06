package ma.projet.maisonconnectee.ia;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;

/**
 * Une série temporelle régulière : des valeurs espacées d'un pas fixe (T8.1). Par exemple, la
 * consommation de la maison heure par heure (en kWh par heure).
 *
 * <p>C'est la donnée d'entrée et de sortie des {@link Predicteur} et des {@link DetecteurAnomalie}.
 * Elle ne contient que des données simples (des instants et des nombres) : on peut l'envoyer
 * telle quelle à un service distant (par exemple en JSON, phase 12). C'est ce qui rend les
 * modèles <b>remplaçables</b> : un modèle local et un modèle distant reçoivent exactement la même
 * série.
 *
 * <p>Les points se suivent toujours au pas exact (pas de trou) : le point d'indice {@code i} et
 * celui d'indice {@code i - pointsParJour()} sont donc à la même heure, un jour d'écart.
 *
 * @param points les points, dans l'ordre chronologique
 * @param pas    l'écart entre deux points consécutifs
 */
public record SerieTemporelle(List<Point> points, Duration pas) {

    /**
     * Un point de la série : le début de la tranche de temps et sa valeur.
     *
     * @param instant le début de la tranche
     * @param valeur  la valeur sur la tranche, par exemple des kWh
     */
    public record Point(LocalDateTime instant, double valeur) {

        /**
         * Vérifie le point.
         *
         * @throws NullPointerException     si l'instant est {@code null}
         * @throws IllegalArgumentException si la valeur n'est pas un nombre fini
         */
        public Point {
            Objects.requireNonNull(instant, "L'instant est obligatoire");
            if (!Double.isFinite(valeur)) {
                throw new IllegalArgumentException("Valeur invalide à " + instant + " : " + valeur);
            }
        }
    }

    /**
     * Vérifie la série et la rend non modifiable.
     *
     * @throws NullPointerException     si la liste ou le pas est {@code null}
     * @throws IllegalArgumentException si le pas n'est pas positif ou si les points ne se suivent
     *                                  pas exactement au pas
     */
    public SerieTemporelle {
        Objects.requireNonNull(pas, "Le pas est obligatoire");
        if (pas.isZero() || pas.isNegative()) {
            throw new IllegalArgumentException("Le pas doit être positif : " + pas);
        }
        points = List.copyOf(points);
        for (int i = 1; i < points.size(); i++) {
            if (!points.get(i).instant().equals(points.get(i - 1).instant().plus(pas))) {
                throw new IllegalArgumentException("Les points doivent se suivre au pas de " + pas
                        + " : " + points.get(i - 1).instant() + " puis " + points.get(i).instant());
            }
        }
    }

    /**
     * Crée une série à partir de valeurs successives.
     *
     * @param debut   l'instant du premier point
     * @param pas     l'écart entre deux points
     * @param valeurs les valeurs, dans l'ordre
     * @return la série
     */
    public static SerieTemporelle depuis(LocalDateTime debut, Duration pas, double... valeurs) {
        List<Point> liste = new ArrayList<>(valeurs.length);
        for (int i = 0; i < valeurs.length; i++) {
            liste.add(new Point(debut.plus(pas.multipliedBy(i)), valeurs[i]));
        }
        return new SerieTemporelle(liste, pas);
    }

    /**
     * Crée une série à partir d'une table « instant → valeur », par exemple la courbe de
     * l'historique de consommation.
     *
     * @param valeurs les valeurs, rangées par instant et espacées du pas
     * @param pas     l'écart entre deux points
     * @return la série
     */
    public static SerieTemporelle depuis(NavigableMap<LocalDateTime, Double> valeurs, Duration pas) {
        List<Point> liste = new ArrayList<>(valeurs.size());
        for (Map.Entry<LocalDateTime, Double> e : valeurs.entrySet()) {
            liste.add(new Point(e.getKey(), e.getValue()));
        }
        return new SerieTemporelle(liste, pas);
    }

    /**
     * Crée une série vide.
     *
     * @param pas le pas qu'aurait la série
     * @return une série sans point
     */
    public static SerieTemporelle vide(Duration pas) {
        return new SerieTemporelle(List.of(), pas);
    }

    /**
     * Retourne le nombre de points.
     *
     * @return le nombre de points
     */
    public int taille() {
        return points.size();
    }

    /**
     * Indique si la série n'a aucun point.
     *
     * @return {@code true} si elle est vide
     */
    public boolean estVide() {
        return points.isEmpty();
    }

    /**
     * Retourne la valeur d'un point.
     *
     * @param i l'indice du point, à partir de 0
     * @return sa valeur
     */
    public double valeur(int i) {
        return points.get(i).valeur();
    }

    /**
     * Retourne l'instant d'un point.
     *
     * @param i l'indice du point, à partir de 0
     * @return le début de sa tranche
     */
    public LocalDateTime instant(int i) {
        return points.get(i).instant();
    }

    /**
     * Retourne toutes les valeurs, dans l'ordre.
     *
     * @return un nouveau tableau
     */
    public double[] valeurs() {
        return points.stream().mapToDouble(Point::valeur).toArray();
    }

    /**
     * Retourne l'instant du premier point.
     *
     * @return le début de la série
     * @throws IllegalStateException si la série est vide
     */
    public LocalDateTime debut() {
        verifierNonVide();
        return points.get(0).instant();
    }

    /**
     * Retourne l'instant qui suit le dernier point : c'est là que commencerait une prédiction.
     *
     * @return la fin de la série (dernier instant + pas)
     * @throws IllegalStateException si la série est vide
     */
    public LocalDateTime fin() {
        verifierNonVide();
        return points.get(points.size() - 1).instant().plus(pas);
    }

    /**
     * Retourne la somme des valeurs (par exemple l'énergie totale en kWh).
     *
     * @return la somme, 0 pour une série vide
     */
    public double total() {
        return points.stream().mapToDouble(Point::valeur).sum();
    }

    /**
     * Retourne le nombre de points dans une journée.
     *
     * @return par exemple 24 pour un pas d'une heure
     * @throws IllegalStateException si le pas ne divise pas exactement une journée
     */
    public int pointsParJour() {
        long jour = Duration.ofDays(1).toSeconds();
        long secondes = pas.toSeconds();
        if (secondes == 0 || jour % secondes != 0) {
            throw new IllegalStateException("Le pas " + pas + " ne divise pas une journée");
        }
        return (int) (jour / secondes);
    }

    /**
     * Retourne une partie de la série.
     *
     * @param de premier indice (compris)
     * @param a  dernier indice (exclu)
     * @return la sous-série
     */
    public SerieTemporelle sousSerie(int de, int a) {
        return new SerieTemporelle(points.subList(de, a), pas);
    }

    /**
     * Retourne la série sans ses {@code n} derniers points (pour tester un modèle sur la fin).
     *
     * @param n le nombre de points à enlever
     * @return la série raccourcie
     */
    public SerieTemporelle sansLesDerniers(int n) {
        return sousSerie(0, Math.max(0, taille() - n));
    }

    /**
     * Retourne les {@code n} derniers points.
     *
     * @param n le nombre de points voulus
     * @return la fin de la série (moins de {@code n} points si la série est courte)
     */
    public SerieTemporelle derniers(int n) {
        return sousSerie(Math.max(0, taille() - n), taille());
    }

    /**
     * Retourne une copie de la série où un point a une autre valeur. Sert à vérifier un détecteur
     * en y injectant un pic, sans toucher aux vraies données.
     *
     * @param i      l'indice du point à changer
     * @param valeur sa nouvelle valeur
     * @return la nouvelle série
     */
    public SerieTemporelle avecValeur(int i, double valeur) {
        List<Point> copie = new ArrayList<>(points);
        copie.set(i, new Point(instant(i), valeur));
        return new SerieTemporelle(copie, pas);
    }

    private void verifierNonVide() {
        if (points.isEmpty()) {
            throw new IllegalStateException("La série est vide");
        }
    }
}
