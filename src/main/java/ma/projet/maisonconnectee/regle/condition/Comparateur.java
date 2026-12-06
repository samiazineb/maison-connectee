package ma.projet.maisonconnectee.regle.condition;

/**
 * Façon de comparer la mesure d'un capteur à un seuil, dans une {@link ConditionSeuil} (T6.2).
 *
 * <p>Chaque constante redéfinit {@link #comparer(double, double)} à sa façon : c'est du
 * <b>polymorphisme</b> à l'intérieur d'une {@code enum}, sans aucun {@code if} ni {@code switch}.
 */
public enum Comparateur {

    /** Strictement supérieur : mesure &gt; seuil. */
    SUPERIEUR(">") {
        @Override
        public boolean comparer(double mesure, double seuil) {
            return mesure > seuil;
        }
    },

    /** Supérieur ou égal : mesure &ge; seuil. */
    SUPERIEUR_OU_EGAL("≥") {
        @Override
        public boolean comparer(double mesure, double seuil) {
            return mesure >= seuil;
        }
    },

    /** Strictement inférieur : mesure &lt; seuil. */
    INFERIEUR("<") {
        @Override
        public boolean comparer(double mesure, double seuil) {
            return mesure < seuil;
        }
    },

    /** Inférieur ou égal : mesure &le; seuil. */
    INFERIEUR_OU_EGAL("≤") {
        @Override
        public boolean comparer(double mesure, double seuil) {
            return mesure <= seuil;
        }
    };

    private final String symbole;

    Comparateur(String symbole) {
        this.symbole = symbole;
    }

    /**
     * Compare une mesure à un seuil.
     *
     * @param mesure la valeur mesurée par le capteur
     * @param seuil  la valeur de référence
     * @return {@code true} si la comparaison est vraie
     */
    public abstract boolean comparer(double mesure, double seuil);

    /**
     * Retourne le symbole mathématique, pour l'affichage.
     *
     * @return par exemple {@code ">"} ou {@code "≤"}
     */
    public String getSymbole() {
        return symbole;
    }

    @Override
    public String toString() {
        return symbole;
    }
}
