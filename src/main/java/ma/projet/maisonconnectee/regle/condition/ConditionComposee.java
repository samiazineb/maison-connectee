package ma.projet.maisonconnectee.regle.condition;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Condition faite de plusieurs autres conditions (T6.1) : classe mère de {@link ConditionEt} et
 * de {@link ConditionOu}.
 *
 * <p><b>Pattern Composite :</b> une condition composée contient des conditions, qui peuvent
 * elles-mêmes être composées. « (mouvement ET nuit) OU fumée » forme ainsi un arbre de conditions,
 * et pour le moteur de règles c'est une condition comme une autre.
 *
 * <p>Classe <b>abstraite</b> : elle regroupe ce que ET et OU ont en commun (la liste des
 * conditions et leur description). Chaque classe fille dit seulement comment combiner les
 * résultats.
 */
public abstract class ConditionComposee implements Condition {

    private final List<Condition> conditions;

    /**
     * Mémorise les conditions à combiner.
     *
     * @param conditions les conditions à combiner (au moins deux)
     * @throws NullPointerException     si la liste ou l'une des conditions est {@code null}
     * @throws IllegalArgumentException s'il y a moins de deux conditions
     */
    protected ConditionComposee(List<Condition> conditions) {
        Objects.requireNonNull(conditions, "La liste des conditions est obligatoire");
        for (Condition condition : conditions) {
            Objects.requireNonNull(condition, "Une condition combinée ne peut pas être nulle");
        }
        if (conditions.size() < 2) {
            throw new IllegalArgumentException("Il faut au moins deux conditions à combiner, pas " + conditions.size());
        }
        this.conditions = List.copyOf(conditions); // copie non modifiable : la condition ne change plus ensuite
    }

    /**
     * Retourne les conditions combinées.
     *
     * @return une liste non modifiable
     */
    public List<Condition> getConditions() {
        return conditions;
    }

    /**
     * Retourne le mot qui relie les conditions dans la description.
     *
     * @return par exemple {@code "ET"}
     */
    protected abstract String operateur();

    @Override
    public String decrire() {
        return conditions.stream()
                .map(ConditionComposee::decrireDans)
                .collect(Collectors.joining(" " + operateur() + " "));
    }

    @Override
    public String toString() {
        return decrire();
    }

    /**
     * Décrit une condition placée à l'intérieur d'une autre. Si elle est elle-même composée, on
     * l'entoure de parenthèses pour qu'il n'y ait aucune ambiguïté : « (A OU B) ET C ».
     *
     * @param condition la condition intérieure
     * @return sa description, entre parenthèses si besoin
     */
    static String decrireDans(Condition condition) {
        return condition instanceof ConditionComposee ? "(" + condition.decrire() + ")" : condition.decrire();
    }
}
