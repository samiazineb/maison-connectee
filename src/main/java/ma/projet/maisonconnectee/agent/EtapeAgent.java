package ma.projet.maisonconnectee.agent;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Une étape faite par l'agent pour répondre : un outil appelé et son résultat (T9.4, T9.5).
 *
 * <p>L'écran de discussion affiche ces étapes sous la réponse : on voit exactement ce que
 * l'assistant a fait dans la maison.
 *
 * @param outil     l'identifiant de l'outil appelé
 * @param arguments les arguments donnés
 * @param resultat  ce que l'outil a répondu
 */
public record EtapeAgent(String outil, Map<String, Object> arguments, ResultatOutil resultat) {

    /** Copie les arguments. */
    public EtapeAgent {
        Objects.requireNonNull(outil);
        Objects.requireNonNull(resultat);
        arguments = new Arguments(arguments).enMap(); // sans les valeurs vides ou null
    }

    /**
     * Décrit l'appel, par exemple {@code allumer(piece = Salon)}.
     *
     * @return le texte
     */
    public String decrireAppel() {
        String args = arguments.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> e.getKey() + " = " + e.getValue())
                .collect(Collectors.joining(", "));
        return outil + "(" + args + ")";
    }
}
