package ma.projet.maisonconnectee.domain.capacite;

/**
 * Capacité d'un appareil qui peut être allumé ou éteint (lampe, chauffage, prise...).
 *
 * <p>Grâce à cette interface, on peut traiter de façon <b>polymorphe</b> tous les appareils
 * « allumables », par exemple pour tout éteindre d'un coup, sans connaître leur classe exacte.
 */
public interface Allumable {

    /** Met l'appareil en marche. Sans effet s'il est déjà allumé. */
    void allumer();

    /** Arrête l'appareil. Sans effet s'il est déjà éteint. */
    void eteindre();

    /**
     * Indique si l'appareil est en marche.
     *
     * @return {@code true} si l'appareil est allumé
     */
    boolean estAllume();

    /**
     * Inverse l'état de l'appareil : l'allume s'il est éteint, l'éteint s'il est allumé.
     * Méthode par défaut : les classes l'obtiennent gratuitement.
     */
    default void basculer() {
        if (estAllume()) {
            eteindre();
        } else {
            allumer();
        }
    }
}
