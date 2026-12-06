package ma.projet.maisonconnectee.consommation;

/**
 * Le coût d'une consommation sur une période, séparé en heures pleines et heures creuses
 * (T7.4, T7.5). Avec un {@link TarifUnique}, tout est compté en heures pleines.
 *
 * @param energiePleines énergie consommée en heures pleines (kWh)
 * @param coutPleines    son coût (MAD)
 * @param energieCreuses énergie consommée en heures creuses (kWh)
 * @param coutCreuses    son coût (MAD)
 */
public record BilanCout(double energiePleines, double coutPleines, double energieCreuses, double coutCreuses) {

    /**
     * Retourne l'énergie totale.
     *
     * @return l'énergie en kWh
     */
    public double energie() {
        return energiePleines + energieCreuses;
    }

    /**
     * Retourne le coût total.
     *
     * @return le coût en MAD
     */
    public double cout() {
        return coutPleines + coutCreuses;
    }

    /**
     * Retourne la part de l'énergie consommée en heures creuses.
     *
     * @return une valeur entre 0 et 1 (0 s'il n'y a aucune consommation)
     */
    public double partCreuses() {
        return energie() > 0 ? energieCreuses / energie() : 0;
    }
}
