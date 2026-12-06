package ma.projet.maisonconnectee.ia.anomalie;

import java.util.Locale;

import ma.projet.maisonconnectee.ia.Anomalie;
import ma.projet.maisonconnectee.ia.Statistiques;

/**
 * Détecte les pics par l'<b>écart interquartile</b> (IQR), avec la règle de Tukey (T8.3).
 *
 * <p>On range les valeurs de référence : le premier quartile Q1 laisse un quart des valeurs en
 * dessous, le troisième quartile Q3 en laisse trois quarts. L'écart interquartile vaut
 * {@code IQR = Q3 − Q1}. Une valeur au-dessus de {@code Q3 + 1,5 × IQR} est anormale ; au-dessus
 * de {@code Q3 + 3 × IQR}, elle est extrême (anomalie forte).
 *
 * <p>Contrairement à la moyenne et à l'écart-type, les quartiles ne sont presque pas influencés
 * par une valeur extrême : un pic passé ne « cache » pas un nouveau pic. Comme pour le score-Z, un
 * IQR minimal ({@code 0.2 kWh} par heure) évite de signaler des écarts insignifiants.
 */
public class DetecteurIQR extends DetecteurStatistique {

    private final double facteur;
    private final double iqrMinimal;

    /** Crée le détecteur avec les réglages habituels : facteur 1.5 (Tukey), IQR minimal 0.2 kWh par heure. */
    public DetecteurIQR() {
        this(1.5, 0.2);
    }

    /**
     * Crée le détecteur.
     *
     * @param facteur    le nombre d'IQR au-dessus de Q3 à partir duquel une valeur est anormale
     * @param iqrMinimal l'écart interquartile minimal, en kWh par heure
     * @throws IllegalArgumentException si un réglage n'est pas strictement positif
     */
    public DetecteurIQR(double facteur, double iqrMinimal) {
        if (!(facteur > 0) || !(iqrMinimal > 0)) {
            throw new IllegalArgumentException("Le facteur et l'IQR minimal doivent être positifs");
        }
        this.facteur = facteur;
        this.iqrMinimal = iqrMinimal;
    }

    @Override
    public String getNom() {
        return "Écart interquartile (IQR)";
    }

    @Override
    public String decrire() {
        return String.format(Locale.ROOT, "Compare chaque heure aux mêmes heures des %d jours précédents : "
                + "au-dessus de Q3 + %.1f × IQR (règle de Tukey), c'est une anomalie.", JOURS_COMPARES, facteur);
    }

    @Override
    protected Verdict juger(double valeur, double[] reference, double heuresParPas) {
        double q1 = Statistiques.quantile(reference, 0.25);
        double q3 = Statistiques.quantile(reference, 0.75);
        double echelle = Math.max(q3 - q1, iqrMinimal * heuresParPas);
        double score = (valeur - q3) / echelle;
        if (score <= facteur) {
            return null;
        }
        Anomalie.Gravite gravite = score > 2 * facteur ? Anomalie.Gravite.FORTE : Anomalie.Gravite.MODEREE;
        return new Verdict(Statistiques.mediane(reference), score, gravite,
                String.format(Locale.ROOT, "%.1f × IQR au-dessus de Q3 (seuil %.1f)", score, facteur));
    }

    /**
     * Retourne le facteur de la règle de Tukey.
     *
     * @return le nombre d'IQR au-dessus de Q3
     */
    public double getFacteur() {
        return facteur;
    }
}
