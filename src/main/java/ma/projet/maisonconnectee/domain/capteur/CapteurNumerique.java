package ma.projet.maisonconnectee.domain.capteur;

import java.util.Locale;

/**
 * Capteur qui mesure une grandeur chiffrée, comprise entre deux bornes physiques (T1.4) :
 * température, humidité, luminosité.
 *
 * <p>Il fixe le paramètre générique de {@link Capteur} à {@code Double}.
 */
public abstract class CapteurNumerique extends Capteur<Double> {

    private final double valeurMin;
    private final double valeurMax;
    private final String unite;
    private final int decimales;

    /**
     * Crée un capteur numérique.
     *
     * @param nom               nom affiché
     * @param piece             nom de la pièce
     * @param puissanceNominale puissance en watts
     * @param valeurMin         plus petite valeur physiquement possible
     * @param valeurMax         plus grande valeur physiquement possible
     * @param unite             unité de la mesure, par exemple {@code "°C"}
     * @param decimales         nombre de décimales à afficher
     * @param mesureInitiale    valeur mesurée au départ
     * @throws IllegalArgumentException si les bornes sont incohérentes ou la mesure hors bornes
     */
    protected CapteurNumerique(String nom, String piece, double puissanceNominale,
                               double valeurMin, double valeurMax, String unite, int decimales,
                               double mesureInitiale) {
        super(nom, piece, puissanceNominale);
        if (valeurMin > valeurMax) {
            throw new IllegalArgumentException("Bornes incohérentes : " + valeurMin + " > " + valeurMax);
        }
        this.valeurMin = valeurMin;
        this.valeurMax = valeurMax;
        this.unite = unite;
        this.decimales = decimales;
        setMesure(mesureInitiale); // les bornes sont connues : la mesure peut être vérifiée
    }

    @Override
    protected void verifierMesure(Double valeur) {
        if (valeur.isNaN() || valeur < valeurMin || valeur > valeurMax) {
            throw new IllegalArgumentException(
                    "Mesure hors limites (" + valeurMin + " à " + valeurMax + " " + unite + ") : " + valeur);
        }
    }

    @Override
    public String getUnite() {
        return unite;
    }

    /**
     * Retourne la plus petite valeur que le capteur peut mesurer.
     *
     * @return la borne basse
     */
    public double getValeurMin() {
        return valeurMin;
    }

    /**
     * Retourne la plus grande valeur que le capteur peut mesurer.
     *
     * @return la borne haute
     */
    public double getValeurMax() {
        return valeurMax;
    }

    @Override
    protected String details() {
        return String.format(Locale.ROOT, "%." + decimales + "f %s", getMesure(), unite);
    }
}
