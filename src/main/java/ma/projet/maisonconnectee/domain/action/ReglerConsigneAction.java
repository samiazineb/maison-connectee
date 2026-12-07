package ma.projet.maisonconnectee.domain.action;

import java.util.Objects;
import java.util.Set;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.capacite.Reglable;

/**
 * Règle la consigne d'un appareil {@link Reglable} : thermostat, climatiseur, chauffage (T5.1).
 *
 * @param <A> le type de l'appareil : à la fois {@link Appareil} et {@link Reglable}
 */
public class ReglerConsigneAction<A extends Appareil & Reglable> implements Action {

    private final A appareil;
    private final double consigne;

    /**
     * Crée l'action.
     *
     * @param appareil l'appareil visé
     * @param consigne la consigne voulue, entre les bornes de l'appareil
     * @throws IllegalArgumentException si la consigne est hors des bornes de l'appareil
     *                                  (vérifié dès la création)
     */
    public ReglerConsigneAction(A appareil, double consigne) {
        this.appareil = Objects.requireNonNull(appareil, "L'appareil est obligatoire");
        if (consigne < appareil.getValeurMin() || consigne > appareil.getValeurMax()) {
            throw new IllegalArgumentException("La consigne de « " + appareil.getNom() + " » doit être entre "
                    + appareil.getValeurMin() + " et " + appareil.getValeurMax() + " " + appareil.getUnite());
        }
        this.consigne = consigne;
    }

    @Override
    public void executer() {
        appareil.setValeurCible(consigne);
    }

    @Override
    public String decrire() {
        return "Régler « " + appareil.getNom() + " » à " + consigne + " " + appareil.getUnite();
    }

    @Override
    public Set<Appareil> getAppareilsVises() {
        return Set.of(appareil);
    }

    /**
     * Retourne l'appareil réglé (utile pour la sauvegarde, T11.1).
     *
     * @return l'appareil
     */
    public A getAppareil() {
        return appareil;
    }

    /**
     * Retourne la consigne appliquée.
     *
     * @return la consigne, dans l'unité de l'appareil
     */
    public double getConsigne() {
        return consigne;
    }

    @Override
    public String toString() {
        return decrire();
    }
}
