package ma.projet.maisonconnectee.agent;

import java.util.List;

/**
 * Ce que le parseur local a compris d'une phrase (T9.2).
 *
 * <p>Interface <b>scellée</b> ({@code sealed}) : il n'existe que ces quatre cas, et le compilateur
 * vérifie qu'un {@code switch} les traite tous.
 */
public sealed interface Comprehension {

    /**
     * Des actions ou des questions à passer au catalogue.
     *
     * @param annonce    une phrase d'introduction (« Je prépare la maison pour la nuit »), ou vide
     * @param intentions les appels d'outils, dans l'ordre
     * @param remarques  des mises en garde à ajouter à la réponse
     */
    record Plan(String annonce, List<Intention> intentions, List<String> remarques) implements Comprehension {
        /** Copie les listes. */
        public Plan {
            intentions = List.copyOf(intentions);
            remarques = List.copyOf(remarques);
        }
    }

    /**
     * Il manque une information : l'assistant pose une question et garde l'intention en attente.
     *
     * @param question  la question posée
     * @param enAttente l'intention à compléter avec la réponse (un argument « piece »)
     */
    record Question(String question, Intention enAttente) implements Comprehension {
    }

    /**
     * Une simple réponse, sans action (salutation, aide, heure...).
     *
     * @param texte la réponse
     */
    record Reponse(String texte) implements Comprehension {
    }

    /**
     * La phrase n'a pas été comprise.
     *
     * @param texte l'explication et des exemples
     */
    record Incompris(String texte) implements Comprehension {
    }
}
