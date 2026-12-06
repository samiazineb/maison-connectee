package ma.projet.maisonconnectee.regle.condition;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import ma.projet.maisonconnectee.domain.capteur.CapteurNumerique;

/**
 * Condition sur la mesure d'un capteur chiffré (température, humidité, luminosité) comparée à un
 * seuil : par exemple « Température salon &gt; 26 °C » (T6.2).
 *
 * <p>Le seuil est vérifié dès la création : un seuil que le capteur ne peut pas mesurer (100 °C
 * pour un capteur qui va de -30 à 60 °C) est refusé, car la règle ne se déclencherait jamais,
 * ou tout le temps.
 */
public class ConditionSeuil implements Condition {

    private final CapteurNumerique capteur;
    private final Comparateur comparateur;
    private final double seuil;

    /**
     * Crée la condition « mesure du capteur [comparateur] seuil ».
     *
     * @param capteur     le capteur surveillé
     * @param comparateur la façon de comparer, par exemple {@link Comparateur#SUPERIEUR}
     * @param seuil       la valeur de référence, dans l'unité du capteur
     * @throws NullPointerException     si le capteur ou le comparateur est {@code null}
     * @throws IllegalArgumentException si le seuil est en dehors de ce que le capteur peut mesurer
     */
    public ConditionSeuil(CapteurNumerique capteur, Comparateur comparateur, double seuil) {
        this.capteur = Objects.requireNonNull(capteur, "Le capteur est obligatoire");
        this.comparateur = Objects.requireNonNull(comparateur, "Le comparateur est obligatoire");
        if (Double.isNaN(seuil) || seuil < capteur.getValeurMin() || seuil > capteur.getValeurMax()) {
            throw new IllegalArgumentException("Seuil impossible pour « " + capteur.getNom() + " », qui mesure de "
                    + formater(capteur.getValeurMin()) + " à " + formater(capteur.getValeurMax()) + unite(capteur)
                    + " : " + seuil);
        }
        this.seuil = seuil;
    }

    @Override
    public boolean estVerifiee(LocalDateTime instant) {
        return comparateur.comparer(capteur.getMesure(), seuil);
    }

    @Override
    public String decrire() {
        return "« " + capteur.getNom() + " » " + comparateur.getSymbole() + " " + formater(seuil) + unite(capteur);
    }

    /**
     * Retourne le capteur surveillé.
     *
     * @return le capteur
     */
    public CapteurNumerique getCapteur() {
        return capteur;
    }

    /**
     * Retourne la façon de comparer.
     *
     * @return le comparateur
     */
    public Comparateur getComparateur() {
        return comparateur;
    }

    /**
     * Retourne la valeur de référence.
     *
     * @return le seuil, dans l'unité du capteur
     */
    public double getSeuil() {
        return seuil;
    }

    @Override
    public String toString() {
        return decrire();
    }

    // " °C" à mettre après un nombre, ou rien si le capteur n'a pas d'unité.
    private static String unite(CapteurNumerique capteur) {
        String unite = capteur.getUnite();
        return unite.isEmpty() ? "" : " " + unite;
    }

    // 26.0 -> "26" et 26.5 -> "26.5" : pas de ".0" inutile dans les descriptions.
    private static String formater(double valeur) {
        return BigDecimal.valueOf(valeur).stripTrailingZeros().toPlainString();
    }
}
