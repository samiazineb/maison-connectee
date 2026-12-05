package ma.projet.maisonconnectee.domain.capteur;

import java.util.Objects;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.capacite.Mesurable;

/**
 * Classe mère de tous les capteurs (T1.4).
 *
 * <p>Classe <b>générique</b> : {@code T} est le type de la mesure. Un capteur de température
 * est un {@code Capteur<Double>}, un capteur de mouvement un {@code Capteur<Boolean>}.
 *
 * <p>Un capteur mesure en permanence : contrairement aux actionneurs, il est <b>allumé dès
 * sa création</b>. Il garde sa dernière mesure ; c'est la simulation (phase 2) qui lui en
 * fournira de nouvelles au fil du temps via {@link #setMesure(Object)}.
 *
 * <p>Règle pour les classes filles : leur constructeur doit appeler
 * {@link #setMesure(Object)} pour donner la première mesure, <i>après</i> avoir rempli leurs
 * propres attributs (sinon {@link #verifierMesure(Object)} ne connaîtrait pas encore leurs
 * règles, par exemple leurs bornes).
 *
 * @param <T> le type de la valeur mesurée
 */
public abstract class Capteur<T> extends Appareil implements Mesurable<T> {

    private T mesure;

    /**
     * Crée un capteur allumé. La première mesure est donnée par la classe fille.
     *
     * @param nom               nom affiché
     * @param piece             nom de la pièce
     * @param puissanceNominale puissance en watts
     */
    protected Capteur(String nom, String piece, double puissanceNominale) {
        super(nom, piece, puissanceNominale);
        setEtat(EtatAppareil.ALLUME);
    }

    @Override
    public T getMesure() {
        return mesure;
    }

    /**
     * Enregistre une nouvelle mesure, après l'avoir vérifiée.
     *
     * @param valeur la nouvelle valeur mesurée
     * @throws NullPointerException     si la valeur est {@code null}
     * @throws IllegalArgumentException si la valeur est incohérente pour ce capteur
     */
    public void setMesure(T valeur) {
        Objects.requireNonNull(valeur, "Une mesure ne peut pas être nulle");
        verifierMesure(valeur);
        this.mesure = valeur;
    }

    /**
     * Vérifie qu'une mesure est cohérente. Par défaut, tout est accepté ; une classe fille
     * redéfinit cette méthode pour imposer ses règles (par exemple une humidité entre 0 et 100 %).
     *
     * @param valeur la valeur à vérifier, jamais {@code null}
     * @throws IllegalArgumentException si la valeur est incohérente
     */
    protected void verifierMesure(T valeur) {
        // Aucune règle par défaut.
    }
}
