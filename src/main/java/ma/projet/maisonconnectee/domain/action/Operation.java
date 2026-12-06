package ma.projet.maisonconnectee.domain.action;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capacite.Allumable;

/**
 * Les opérations simples qu'on peut faire sur un appareil, sans paramètre (T5.1).
 *
 * <p>Chaque constante de l'enum porte son <b>propre comportement</b> : elle redéfinit les
 * méthodes {@link #sAppliqueA(Appareil)} et {@link #appliquer(Appareil)}. C'est une façon
 * compacte d'écrire six petites stratégies sans créer six classes.
 */
public enum Operation {

    ALLUMER("Allumer") {
        @Override
        public boolean sAppliqueA(Appareil appareil) {
            return appareil instanceof Allumable;
        }

        @Override
        protected void faire(Appareil appareil) {
            ((Allumable) appareil).allumer();
        }
    },

    ETEINDRE("Éteindre") {
        @Override
        public boolean sAppliqueA(Appareil appareil) {
            return appareil instanceof Allumable;
        }

        @Override
        protected void faire(Appareil appareil) {
            ((Allumable) appareil).eteindre();
        }
    },

    OUVRIR("Ouvrir") {
        @Override
        public boolean sAppliqueA(Appareil appareil) {
            return appareil instanceof Volet;
        }

        @Override
        protected void faire(Appareil appareil) {
            ((Volet) appareil).ouvrir();
        }
    },

    FERMER("Fermer") {
        @Override
        public boolean sAppliqueA(Appareil appareil) {
            return appareil instanceof Volet;
        }

        @Override
        protected void faire(Appareil appareil) {
            ((Volet) appareil).fermer();
        }
    },

    VERROUILLER("Verrouiller") {
        @Override
        public boolean sAppliqueA(Appareil appareil) {
            return appareil instanceof Serrure;
        }

        @Override
        protected void faire(Appareil appareil) {
            ((Serrure) appareil).verrouiller();
        }
    },

    DEVERROUILLER("Déverrouiller") {
        @Override
        public boolean sAppliqueA(Appareil appareil) {
            return appareil instanceof Serrure;
        }

        @Override
        protected void faire(Appareil appareil) {
            ((Serrure) appareil).deverrouiller();
        }
    };

    private final String verbe;

    Operation(String verbe) {
        this.verbe = verbe;
    }

    /**
     * Indique si cette opération a un sens pour un appareil (on n'« ouvre » pas une lampe).
     *
     * @param appareil l'appareil visé
     * @return {@code true} si l'opération peut lui être appliquée
     */
    public abstract boolean sAppliqueA(Appareil appareil);

    /**
     * Fait l'opération, sans vérification : appelée par {@link #appliquer(Appareil)}.
     *
     * @param appareil un appareil compatible
     */
    protected abstract void faire(Appareil appareil);

    /**
     * Applique l'opération à un appareil.
     *
     * @param appareil l'appareil visé
     * @throws IllegalArgumentException si l'opération ne s'applique pas à cet appareil
     */
    public void appliquer(Appareil appareil) {
        if (!sAppliqueA(appareil)) {
            throw new IllegalArgumentException(verbe + " ne s'applique pas à « " + appareil.getNom() + " »");
        }
        faire(appareil);
    }

    /**
     * Retourne le verbe de l'opération, pour l'affichage.
     *
     * @return par exemple {@code "Éteindre"}
     */
    public String getVerbe() {
        return verbe;
    }
}
