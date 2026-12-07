package ma.projet.maisonconnectee.domain.action;

import java.util.Objects;
import java.util.Set;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.capacite.Variable;

/**
 * Règle le niveau (0 à 100 %) d'un appareil {@link Variable} : intensité d'une lampe,
 * vitesse d'un ventilateur, ouverture d'un volet (T5.1).
 *
 * <p>Le paramètre générique {@code A extends Appareil & Variable} est une <b>borne multiple</b> :
 * le compilateur n'accepte qu'un objet qui est <i>à la fois</i> un appareil (pour avoir son
 * nom) et {@code Variable} (pour avoir {@code setNiveau}). Impossible de créer cette action
 * sur une simple lampe on/off.
 *
 * @param <A> le type de l'appareil
 */
public class ReglerNiveauAction<A extends Appareil & Variable> implements Action {

    private final A appareil;
    private final int niveau;

    /**
     * Crée l'action.
     *
     * @param appareil l'appareil visé
     * @param niveau   le niveau voulu, de 0 à 100
     * @throws IllegalArgumentException si le niveau est hors de 0 à 100
     */
    public ReglerNiveauAction(A appareil, int niveau) {
        this.appareil = Objects.requireNonNull(appareil, "L'appareil est obligatoire");
        this.niveau = Variable.verifierNiveau(niveau);
    }

    @Override
    public void executer() {
        appareil.setNiveau(niveau);
    }

    @Override
    public String decrire() {
        return "Régler « " + appareil.getNom() + " » à " + niveau + " %";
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
     * Retourne le niveau appliqué.
     *
     * @return le niveau, de 0 à 100
     */
    public int getNiveau() {
        return niveau;
    }

    @Override
    public String toString() {
        return decrire();
    }
}
