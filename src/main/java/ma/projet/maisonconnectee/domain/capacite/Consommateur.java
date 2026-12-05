package ma.projet.maisonconnectee.domain.capacite;

/**
 * Capacité d'un appareil qui consomme de l'électricité.
 *
 * <p>On distingue deux grandeurs :
 * <ul>
 *   <li>la <b>puissance</b> en watts (W) : ce que l'appareil consomme à un instant donné ;</li>
 *   <li>l'<b>énergie</b> en kilowattheures (kWh) : ce qu'il a consommé au total.
 *       Énergie (kWh) = puissance (W) × durée (h) / 1000.</li>
 * </ul>
 */
public interface Consommateur {

    /**
     * Retourne la puissance que l'appareil consomme en fonctionnement normal.
     *
     * @return la puissance nominale en watts, toujours positive ou nulle
     */
    double getPuissanceNominale();

    /**
     * Retourne la puissance consommée en ce moment.
     *
     * @return la puissance actuelle en watts ; 0 quand l'appareil est éteint
     */
    double getPuissanceActuelle();

    /**
     * Retourne l'énergie consommée depuis la création de l'appareil.
     *
     * @return l'énergie totale en kilowattheures
     */
    double getEnergieConsommee();
}
