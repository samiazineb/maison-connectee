package ma.projet.maisonconnectee.ia.anomalie;

import java.util.Locale;

import ma.projet.maisonconnectee.ia.Anomalie;
import ma.projet.maisonconnectee.ia.Statistiques;

/**
 * Détecte les pics par le <b>score-Z</b> (T8.3).
 *
 * <p>Le score-Z mesure à combien d'écarts-types de la moyenne se trouve une valeur :
 * {@code z = (valeur − moyenne) / écart-type}. Au-delà de 3, la valeur est très rare si la
 * consommation suit son habitude : c'est une anomalie (au-delà de 6, une anomalie forte).
 *
 * <p>Quand la référence ne varie presque pas (la nuit, la maison consomme toujours la même
 * chose), l'écart-type est quasi nul et le moindre écart donnerait un score énorme. On impose donc
 * un écart-type minimal ({@code 0.1 kWh} par heure par défaut) : il faut au moins 0,3 kWh de plus
 * que d'habitude dans l'heure pour parler d'anomalie.
 */
public class DetecteurScoreZ extends DetecteurStatistique {

    private final double seuil;
    private final double ecartTypeMinimal;

    /** Crée le détecteur avec les réglages habituels : seuil 3, écart-type minimal 0.1 kWh par heure. */
    public DetecteurScoreZ() {
        this(3.0, 0.1);
    }

    /**
     * Crée le détecteur.
     *
     * @param seuil            le score à partir duquel une valeur est anormale (par exemple 3)
     * @param ecartTypeMinimal l'écart-type minimal, en kWh par heure
     * @throws IllegalArgumentException si un réglage n'est pas strictement positif
     */
    public DetecteurScoreZ(double seuil, double ecartTypeMinimal) {
        if (!(seuil > 0) || !(ecartTypeMinimal > 0)) {
            throw new IllegalArgumentException("Le seuil et l'écart-type minimal doivent être positifs");
        }
        this.seuil = seuil;
        this.ecartTypeMinimal = ecartTypeMinimal;
    }

    @Override
    public String getNom() {
        return "Score Z";
    }

    @Override
    public String decrire() {
        return String.format(Locale.ROOT, "Compare chaque heure aux mêmes heures des %d jours précédents : "
                + "à plus de %.0f écarts-types au-dessus de la moyenne, c'est une anomalie.", JOURS_COMPARES, seuil);
    }

    @Override
    protected Verdict juger(double valeur, double[] reference, double heuresParPas) {
        double moyenne = Statistiques.moyenne(reference);
        double ecartType = Math.max(Statistiques.ecartType(reference), ecartTypeMinimal * heuresParPas);
        double z = (valeur - moyenne) / ecartType;
        if (z < seuil) {
            return null;
        }
        Anomalie.Gravite gravite = z >= 2 * seuil ? Anomalie.Gravite.FORTE : Anomalie.Gravite.MODEREE;
        return new Verdict(moyenne, z, gravite, String.format(Locale.ROOT, "score z = %.1f (seuil %.0f)", z, seuil));
    }

    /**
     * Retourne le seuil de détection.
     *
     * @return le score minimal d'une anomalie
     */
    public double getSeuil() {
        return seuil;
    }
}
