package ma.projet.maisonconnectee.ia.habitude;

import java.util.List;

/**
 * Une façon de repérer une habitude et d'en tirer une règle (T8.5), pattern <b>Strategy</b>.
 *
 * <p>Le {@link SuggesteurRegles} applique toutes ses stratégies, puis écarte ce que les règles
 * existantes font déjà.
 */
@FunctionalInterface
public interface StrategieSuggestion {

    /**
     * Cherche des habitudes dans l'observation et propose les règles correspondantes.
     *
     * @param observation ce qui a été observé
     * @return les suggestions, éventuellement aucune
     */
    List<SuggestionRegle> suggerer(Observation observation);
}
