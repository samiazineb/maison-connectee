package ma.projet.maisonconnectee.regle.condition;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Condition remplie quand <b>toutes</b> ses conditions le sont (T6.1) : « mouvement ET nuit ».
 */
public class ConditionEt extends ConditionComposee {

    /**
     * Combine des conditions qui devront toutes être remplies.
     *
     * @param conditions les conditions (au moins deux)
     * @throws NullPointerException     si l'une des conditions est {@code null}
     * @throws IllegalArgumentException s'il y a moins de deux conditions
     */
    public ConditionEt(Condition... conditions) {
        this(Arrays.asList(conditions));
    }

    /**
     * Combine des conditions qui devront toutes être remplies.
     *
     * @param conditions les conditions (au moins deux)
     * @throws NullPointerException     si la liste ou l'une des conditions est {@code null}
     * @throws IllegalArgumentException s'il y a moins de deux conditions
     */
    public ConditionEt(List<Condition> conditions) {
        super(conditions);
    }

    /**
     * Vraie si toutes les conditions sont vraies. L'évaluation s'arrête à la première condition
     * fausse : inutile de regarder les suivantes.
     */
    @Override
    public boolean estVerifiee(LocalDateTime instant) {
        return getConditions().stream().allMatch(condition -> condition.estVerifiee(instant));
    }

    /**
     * Ajoute une condition à la liste : « A ET B » puis {@code et(C)} donne « A ET B ET C »,
     * plus lisible que « (A ET B) ET C ».
     */
    @Override
    public Condition et(Condition autre) {
        List<Condition> toutes = new ArrayList<>(getConditions());
        toutes.add(autre);
        return new ConditionEt(toutes);
    }

    @Override
    protected String operateur() {
        return "ET";
    }
}
