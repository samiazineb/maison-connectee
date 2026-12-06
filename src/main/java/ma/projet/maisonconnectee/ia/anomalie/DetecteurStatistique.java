package ma.projet.maisonconnectee.ia.anomalie;

import java.util.ArrayList;
import java.util.List;

import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Anomalie;
import ma.projet.maisonconnectee.ia.DetecteurAnomalie;
import ma.projet.maisonconnectee.ia.Formats;
import ma.projet.maisonconnectee.ia.SerieTemporelle;

/**
 * Base commune des détecteurs statistiques (T8.3), écrite avec le pattern <b>Patron de
 * méthode</b> (Template Method).
 *
 * <p>La méthode {@link #detecter(SerieTemporelle)} fixe les étapes, identiques pour tous :
 * <ol>
 *   <li>pour chaque heure, rassembler la <b>référence</b> : ce qui a été consommé aux mêmes
 *       moments (à une heure près) les 7 jours précédents. On compare ainsi 15 h à 15 h, et non à
 *       3 h du matin : une clim qui tourne tous les après-midi n'est pas une anomalie ;</li>
 *   <li>demander à la sous-classe si la valeur est anormale par rapport à cette référence
 *       ({@link #juger}) : c'est la seule étape qui change d'une méthode à l'autre (score-Z,
 *       écart interquartile...).</li>
 * </ol>
 *
 * <p>Inclure l'heure d'avant et l'heure d'après dans la référence rend le détecteur tolérant aux
 * petits décalages d'horaire (une clim qui démarre à 13 h un jour et à 14 h le lendemain).
 */
public abstract class DetecteurStatistique implements DetecteurAnomalie {

    /** Nombre de jours précédents comparés. */
    public static final int JOURS_COMPARES = 7;

    /** Nombre de pas de tolérance de chaque côté (une heure avant et une heure après). */
    public static final int VOISINS = 1;

    /**
     * Le jugement d'une valeur par la sous-classe.
     *
     * @param normale     la valeur habituelle (moyenne ou médiane de la référence)
     * @param score       la force de l'anomalie
     * @param gravite     modérée ou forte
     * @param explication le calcul, en clair
     */
    protected record Verdict(double normale, double score, Anomalie.Gravite gravite, String explication) {
    }

    /** Constructeur des sous-classes (score-Z, écart interquartile...). */
    protected DetecteurStatistique() {
    }

    /**
     * {@inheritDoc}
     *
     * <p>Les points de la première journée ne sont pas jugés : on ne sait pas encore ce qui est
     * normal pour eux.
     *
     * @throws AnalyseImpossibleException si la série ne dépasse pas une journée
     */
    @Override
    public final List<Anomalie> detecter(SerieTemporelle serie) {
        int parJour = serie.pointsParJour();
        if (serie.taille() <= parJour) {
            throw new AnalyseImpossibleException("Il faut plus de " + Formats.duree(serie.pas().multipliedBy(parJour))
                    + " d'historique pour connaître la consommation habituelle ("
                    + Formats.duree(serie.pas().multipliedBy(serie.taille())) + " disponibles).");
        }
        double[] valeurs = serie.valeurs();
        double heuresParPas = serie.pas().toSeconds() / 3600.0;
        List<Anomalie> anomalies = new ArrayList<>();
        for (int i = parJour; i < valeurs.length; i++) {
            Verdict verdict = juger(valeurs[i], reference(valeurs, i, parJour), heuresParPas);
            if (verdict != null) {
                anomalies.add(new Anomalie(serie.instant(i), serie.pas(), valeurs[i], verdict.normale(),
                        verdict.score(), verdict.gravite(), verdict.explication()));
            }
        }
        return anomalies;
    }

    /**
     * Rassemble les valeurs des mêmes moments, à {@link #VOISINS} pas près, sur les
     * {@link #JOURS_COMPARES} jours précédents.
     *
     * @param valeurs  toutes les valeurs de la série
     * @param i        l'indice du point jugé
     * @param parJour  le nombre de points par jour
     * @return la référence (au moins une valeur si {@code i >= parJour})
     */
    static double[] reference(double[] valeurs, int i, int parJour) {
        List<Double> reference = new ArrayList<>();
        for (int jour = 1; jour <= JOURS_COMPARES; jour++) {
            int memeMoment = i - jour * parJour;
            for (int decalage = -VOISINS; decalage <= VOISINS; decalage++) {
                int j = memeMoment + decalage;
                if (j >= 0 && j < i) {
                    reference.add(valeurs[j]);
                }
            }
        }
        return reference.stream().mapToDouble(Double::doubleValue).toArray();
    }

    /**
     * Juge une valeur par rapport à sa référence : c'est l'étape propre à chaque méthode.
     *
     * @param valeur       la valeur observée
     * @param reference    les valeurs des mêmes moments les jours précédents (au moins une)
     * @param heuresParPas la durée d'un point en heures, pour exprimer les seuils minimaux par heure
     * @return le verdict si la valeur est anormalement haute, {@code null} sinon
     */
    protected abstract Verdict juger(double valeur, double[] reference, double heuresParPas);

    @Override
    public String toString() {
        return getNom();
    }
}
