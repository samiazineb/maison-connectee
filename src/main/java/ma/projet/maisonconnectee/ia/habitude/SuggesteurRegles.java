package ma.projet.maisonconnectee.ia.habitude;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.regle.Regle;

/**
 * Propose des règles d'automatisation à partir des habitudes observées (T8.5).
 *
 * <p>Il applique trois stratégies ({@link StrategieSuggestion}) :
 * <ul>
 *   <li>un appareil qui fonctionne souvent dans une pièce vide → l'éteindre quand la pièce est vide ;</li>
 *   <li>une lampe qui reste allumée en plein jour → l'éteindre chaque matin ;</li>
 *   <li>un geste fait à la main à la même heure plusieurs jours → le faire automatiquement.</li>
 * </ul>
 * Puis il écarte ce qui existe déjà : une règle du même nom, ou une règle qui fait déjà la même
 * opération sur le même appareil. Une suggestion acceptée disparaît donc d'elle-même.
 */
public class SuggesteurRegles {

    private static final Logger log = LoggerFactory.getLogger(SuggesteurRegles.class);

    private final List<StrategieSuggestion> strategies;

    /** Crée le suggesteur avec les trois stratégies de l'application. */
    public SuggesteurRegles() {
        this(List.of(new SuggestionPieceVide(), new SuggestionEclairage(), new SuggestionRoutine()));
    }

    /**
     * Crée un suggesteur avec ses propres stratégies.
     *
     * @param strategies les stratégies à appliquer, dans l'ordre
     */
    public SuggesteurRegles(List<StrategieSuggestion> strategies) {
        this.strategies = List.copyOf(strategies);
    }

    /**
     * Propose les règles utiles qui n'existent pas encore.
     *
     * @param observation ce qui a été observé
     * @param existantes  les règles déjà créées
     * @return les suggestions, sans doublon
     */
    public List<SuggestionRegle> suggerer(Observation observation, Collection<Regle> existantes) {
        List<SuggestionRegle> resultat = new ArrayList<>();
        Set<String> noms = new HashSet<>();
        for (StrategieSuggestion strategie : strategies) {
            try {
                for (SuggestionRegle suggestion : strategie.suggerer(observation)) {
                    if (!dejaCouverte(suggestion, existantes) && noms.add(suggestion.nom().toLowerCase(Locale.ROOT))) {
                        resultat.add(suggestion);
                    }
                }
            } catch (RuntimeException e) {
                log.warn("Une stratégie de suggestion a échoué : {}", e.toString());
            }
        }
        return List.copyOf(resultat);
    }

    /**
     * Indique si une règle existante fait déjà ce que propose la suggestion.
     *
     * @param suggestion la suggestion
     * @param existantes les règles existantes
     * @return {@code true} si une règle porte le même nom, ou fait la même opération sur le même appareil
     */
    static boolean dejaCouverte(SuggestionRegle suggestion, Collection<Regle> existantes) {
        for (Regle regle : existantes) {
            if (regle.getNom().equalsIgnoreCase(suggestion.nom())) {
                return true;
            }
            if (regle.getAction() instanceof ActionAppareil action && action.getAppareil().equals(suggestion.appareil())
                    && action.getOperation() == suggestion.operation()) {
                return true;
            }
        }
        return false;
    }
}
