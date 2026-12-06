package ma.projet.maisonconnectee.agent;

import java.util.List;
import java.util.Objects;

/**
 * La réponse de l'assistant à un message (T9.4).
 *
 * @param texte   ce que l'assistant dit à l'utilisateur
 * @param etapes  les outils appelés, dans l'ordre (vide si l'assistant a seulement parlé)
 * @param moteur  qui a compris la phrase : « Claude » ou « Local »
 * @param remarque une précision sur le moteur (par exemple « Claude indisponible : réponse
 *                 locale »), ou une chaîne vide
 */
public record ReponseAgent(String texte, List<EtapeAgent> etapes, String moteur, String remarque) {

    /** Copie les étapes. */
    public ReponseAgent {
        Objects.requireNonNull(texte);
        Objects.requireNonNull(moteur);
        etapes = List.copyOf(etapes);
        remarque = remarque == null ? "" : remarque;
    }

    /**
     * Indique si l'assistant a changé quelque chose dans la maison.
     *
     * @return {@code true} si au moins une étape a agi
     */
    public boolean aAgi() {
        return etapes.stream().anyMatch(e -> e.resultat().action());
    }

    /**
     * Retourne une copie avec une remarque.
     *
     * @param remarque la remarque
     * @return la nouvelle réponse
     */
    public ReponseAgent avecRemarque(String remarque) {
        return new ReponseAgent(texte, etapes, moteur, remarque);
    }
}
