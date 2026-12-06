package ma.projet.maisonconnectee.regle.condition;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Condition remplie dès qu'<b>au moins une</b> de ses conditions l'est (T6.1) :
 * « fumée OU température &gt; 50 °C ».
 */
public class ConditionOu extends ConditionComposee {

    /**
     * Combine des conditions dont une seule suffira.
     *
     * @param conditions les conditions (au moins deux)
     * @throws NullPointerException     si l'une des conditions est {@code null}
     * @throws IllegalArgumentException s'il y a moins de deux conditions
     */
    public ConditionOu(Condition... conditions) {
        this(Arrays.asList(conditions));
    }

    /**
     * Combine des conditions dont une seule suffira.
     *
     * @param conditions les conditions (au moins deux)
     * @throws NullPointerException     si la liste ou l'une des conditions est {@code null}
     * @throws IllegalArgumentException s'il y a moins de deux conditions
     */
    public ConditionOu(List<Condition> conditions) {
        super(conditions);
    }

    /**
     * Vraie si au moins une condition est vraie. L'évaluation s'arrête à la première condition
     * vraie : inutile de regarder les suivantes.
     */
    @Override
    public boolean estVerifiee(LocalDateTime instant) {
        return getConditions().stream().anyMatch(condition -> condition.estVerifiee(instant));
    }

    /**
     * Ajoute une condition à la liste : « A OU B » puis {@code ou(C)} donne « A OU B OU C »,
     * plus lisible que « (A OU B) OU C ».
     */
    @Override
    public Condition ou(Condition autre) {
        List<Condition> toutes = new ArrayList<>(getConditions());
        toutes.add(autre);
        return new ConditionOu(toutes);
    }

    @Override
    protected String operateur() {
        return "OU";
    }
}
