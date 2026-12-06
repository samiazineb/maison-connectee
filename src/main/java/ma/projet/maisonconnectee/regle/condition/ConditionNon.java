package ma.projet.maisonconnectee.regle.condition;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Condition remplie quand une autre ne l'est <b>pas</b> (T6.1) : « NON mouvement ».
 */
public class ConditionNon implements Condition {

    private final Condition condition;

    /**
     * Crée l'inverse d'une condition.
     *
     * @param condition la condition à inverser
     * @throws NullPointerException si la condition est {@code null}
     */
    public ConditionNon(Condition condition) {
        this.condition = Objects.requireNonNull(condition, "La condition à inverser est obligatoire");
    }

    @Override
    public boolean estVerifiee(LocalDateTime instant) {
        return !condition.estVerifiee(instant);
    }

    /** NON (NON A) = A : on retrouve simplement la condition de départ. */
    @Override
    public Condition non() {
        return condition;
    }

    @Override
    public String decrire() {
        return "NON " + ConditionComposee.decrireDans(condition);
    }

    /**
     * Retourne la condition inversée.
     *
     * @return la condition de départ
     */
    public Condition getCondition() {
        return condition;
    }

    @Override
    public String toString() {
        return decrire();
    }
}
