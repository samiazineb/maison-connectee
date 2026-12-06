package ma.projet.maisonconnectee.ia.prediction;

import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Predicteur;
import ma.projet.maisonconnectee.ia.SerieTemporelle;

/**
 * Prédit chaque heure par la moyenne de la même heure sur les derniers jours (T8.4).
 *
 * <p>C'est une <b>moyenne mobile saisonnière</b> : la consommation d'une maison suit un cycle de
 * 24 h (la clim l'après-midi, les lampes le soir...). Pour prédire demain à 15 h, on fait la
 * moyenne de ce qui a été consommé à 15 h les {@code jours} derniers jours. La fenêtre « glisse »
 * avec le temps : un changement d'habitude est pris en compte au bout de quelques jours.
 */
public class PredicteurMoyenneMobile implements Predicteur {

    private final int jours;

    /**
     * Crée le modèle.
     *
     * @param jours le nombre de jours moyennés (au moins 1)
     * @throws IllegalArgumentException si {@code jours} est inférieur à 1
     */
    public PredicteurMoyenneMobile(int jours) {
        if (jours < 1) {
            throw new IllegalArgumentException("Il faut moyenner au moins un jour : " + jours);
        }
        this.jours = jours;
    }

    @Override
    public String getNom() {
        return "Moyenne mobile (" + jours + " j)";
    }

    @Override
    public String decrire() {
        return "Chaque heure est prédite par la moyenne de la même heure sur les " + jours
                + " derniers jours connus.";
    }

    /**
     * {@inheritDoc}
     *
     * <p>Il faut au moins une journée d'historique. Pour un point à plus de 24 h dans le futur,
     * on remonte aux jours déjà connus (le jour prédit juste avant n'est pas réutilisé).
     */
    @Override
    public SerieTemporelle predire(SerieTemporelle historique, int horizon) {
        Verifications.horizon(horizon);
        int parJour = historique.pointsParJour();
        Verifications.historique(historique, parJour);
        double[] v = historique.valeurs();
        int n = v.length;
        double[] prevu = new double[horizon];
        for (int k = 0; k < horizon; k++) {
            double somme = 0;
            int compte = 0;
            // Même heure un jour plus tôt, puis deux jours plus tôt... en sautant ce qui n'est pas encore connu.
            for (int j = n + k - parJour; j >= 0 && compte < jours; j -= parJour) {
                if (j < n) {
                    somme += v[j];
                    compte++;
                }
            }
            if (compte == 0) {
                // Impossible avec au moins une journée d'historique, mais on préfère un message à une division par 0.
                throw new AnalyseImpossibleException("Historique insuffisant pour la moyenne mobile.");
            }
            prevu[k] = somme / compte;
        }
        return SerieTemporelle.depuis(historique.fin(), historique.pas(), prevu);
    }

    /**
     * Retourne le nombre de jours moyennés.
     *
     * @return le nombre de jours
     */
    public int getJours() {
        return jours;
    }

    @Override
    public String toString() {
        return getNom();
    }
}
