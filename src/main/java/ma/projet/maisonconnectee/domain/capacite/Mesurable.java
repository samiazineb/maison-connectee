package ma.projet.maisonconnectee.domain.capacite;

/**
 * Capacité d'un appareil qui produit une mesure : c'est le rôle de tous les capteurs.
 *
 * <p>L'interface est <b>générique</b> : le type {@code T} de la mesure dépend du capteur.
 * Par exemple, un capteur de température est un {@code Mesurable<Double>}, alors qu'un
 * capteur de mouvement est un {@code Mesurable<Boolean>}. Le compilateur vérifie ainsi
 * qu'on n'utilise pas une mesure avec le mauvais type.
 *
 * @param <T> le type de la valeur mesurée
 */
public interface Mesurable<T> {

    /**
     * Retourne la dernière valeur mesurée par le capteur.
     *
     * @return la mesure actuelle
     */
    T getMesure();

    /**
     * Retourne l'unité de la mesure.
     *
     * @return par exemple {@code "°C"}, {@code "%"} ou {@code "lux"} ; chaîne vide si la
     *         mesure n'a pas d'unité (mouvement détecté ou non, par exemple)
     */
    String getUnite();
}
