package ma.projet.maisonconnectee.consommation;

import java.time.LocalDateTime;

/**
 * Les périodes proposées par le sélecteur de l'écran « Consommation » (T7.4).
 *
 * <p>Chaque constante sait calculer son début à partir de l'instant simulé actuel : c'est
 * l'enum qui porte le comportement, pas un {@code switch} dans l'interface.
 */
public enum Periode {

    /** La dernière heure simulée. */
    DERNIERE_HEURE("Dernière heure") {
        @Override
        public LocalDateTime debut(LocalDateTime maintenant) {
            return maintenant.minusHours(1);
        }
    },
    /** Depuis minuit (heure simulée). */
    AUJOURDHUI("Aujourd'hui") {
        @Override
        public LocalDateTime debut(LocalDateTime maintenant) {
            return maintenant.toLocalDate().atStartOfDay();
        }
    },
    /** Les 24 dernières heures. */
    DERNIERES_24H("24 heures") {
        @Override
        public LocalDateTime debut(LocalDateTime maintenant) {
            return maintenant.minusDays(1);
        }
    },
    /** Les 7 derniers jours. */
    SEPT_JOURS("7 jours") {
        @Override
        public LocalDateTime debut(LocalDateTime maintenant) {
            return maintenant.minusDays(7);
        }
    },
    /** Tout l'historique. */
    TOUT("Depuis le début") {
        @Override
        public LocalDateTime debut(LocalDateTime maintenant) {
            return LocalDateTime.MIN;
        }
    };

    private final String libelle;

    Periode(String libelle) {
        this.libelle = libelle;
    }

    /**
     * Calcule le début de la période.
     *
     * @param maintenant l'instant simulé actuel (fin de la période)
     * @return le début de la période ({@link LocalDateTime#MIN} pour « depuis le début »)
     */
    public abstract LocalDateTime debut(LocalDateTime maintenant);

    /**
     * Retourne le texte affiché sur le bouton.
     *
     * @return le libellé
     */
    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
