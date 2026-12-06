package ma.projet.maisonconnectee.regle;

/**
 * Priorité d'une règle (T6.5) : quand deux règles veulent commander le même appareil, c'est la
 * plus prioritaire qui l'emporte.
 *
 * <p>Les constantes sont déclarées de la moins prioritaire à la plus prioritaire : une enum Java
 * se compare dans l'ordre de déclaration ({@link #compareTo}), il n'y a donc pas besoin de
 * stocker un numéro.
 */
public enum Priorite {

    /** Règle de confort ou d'économie d'énergie : elle cède devant toutes les autres. */
    BASSE("Basse"),
    /** Priorité par défaut d'une règle. */
    NORMALE("Normale"),
    /** Règle de sécurité (fumée, intrusion) : elle passe avant toutes les autres. */
    HAUTE("Haute");

    private final String libelle;

    Priorite(String libelle) {
        this.libelle = libelle;
    }

    /**
     * Retourne le nom affiché de la priorité.
     *
     * @return par exemple {@code "Haute"}
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * Indique si cette priorité est strictement plus forte qu'une autre.
     *
     * @param autre la priorité à comparer
     * @return {@code true} si cette priorité l'emporte sur l'autre
     */
    public boolean depasse(Priorite autre) {
        return compareTo(autre) > 0;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
