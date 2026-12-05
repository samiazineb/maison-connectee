package ma.projet.maisonconnectee.domain.capacite;

/**
 * Capacité d'un appareil qui vise une valeur cible dans une unité donnée
 * (thermostat réglé à 21 °C, climatiseur réglé à 24 °C...).
 *
 * <p>Différence avec {@link Variable} : un appareil {@code Variable} a un niveau générique 0–100,
 * alors qu'un appareil {@code Reglable} a une consigne exprimée dans une vraie unité, avec ses
 * propres bornes.
 */
public interface Reglable {

    /**
     * Retourne la consigne actuelle.
     *
     * @return la valeur cible, exprimée dans {@link #getUnite()}
     */
    double getValeurCible();

    /**
     * Change la consigne.
     *
     * @param valeur nouvelle valeur cible, entre {@link #getValeurMin()} et {@link #getValeurMax()}
     * @throws IllegalArgumentException si la valeur est hors des bornes
     */
    void setValeurCible(double valeur);

    /**
     * Retourne la borne basse de la consigne.
     *
     * @return la plus petite consigne autorisée
     */
    double getValeurMin();

    /**
     * Retourne la borne haute de la consigne.
     *
     * @return la plus grande consigne autorisée
     */
    double getValeurMax();

    /**
     * Retourne l'unité de la consigne.
     *
     * @return par exemple {@code "°C"}
     */
    String getUnite();
}
