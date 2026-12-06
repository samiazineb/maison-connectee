package ma.projet.maisonconnectee.domain.action;

import java.util.Objects;
import java.util.Set;

import ma.projet.maisonconnectee.domain.Appareil;

/**
 * Applique une {@link Operation} à un appareil précis : « Éteindre la lampe du couloir »,
 * « Verrouiller la porte d'entrée »... (T5.1).
 */
public class ActionAppareil implements Action {

    private final Appareil appareil;
    private final Operation operation;

    /**
     * Crée l'action.
     *
     * @param appareil  l'appareil visé
     * @param operation l'opération à faire
     * @throws IllegalArgumentException si l'opération n'a pas de sens pour cet appareil
     *                                  (vérifié dès la création, pas au moment d'exécuter)
     */
    public ActionAppareil(Appareil appareil, Operation operation) {
        this.appareil = Objects.requireNonNull(appareil, "L'appareil est obligatoire");
        this.operation = Objects.requireNonNull(operation, "L'opération est obligatoire");
        if (!operation.sAppliqueA(appareil)) {
            throw new IllegalArgumentException(operation.getVerbe() + " ne s'applique pas à « " + appareil.getNom() + " »");
        }
    }

    @Override
    public void executer() {
        operation.appliquer(appareil);
    }

    @Override
    public String decrire() {
        return operation.getVerbe() + " « " + appareil.getNom() + " »";
    }

    @Override
    public Set<Appareil> getAppareilsVises() {
        return Set.of(appareil);
    }

    /**
     * Retourne l'appareil visé.
     *
     * @return l'appareil
     */
    public Appareil getAppareil() {
        return appareil;
    }

    /**
     * Retourne l'opération faite.
     *
     * @return l'opération
     */
    public Operation getOperation() {
        return operation;
    }

    @Override
    public String toString() {
        return decrire();
    }
}
