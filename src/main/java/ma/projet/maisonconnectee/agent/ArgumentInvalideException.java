package ma.projet.maisonconnectee.agent;

/**
 * Levée quand un outil de l'agent reçoit des arguments qu'il ne peut pas utiliser : paramètre
 * manquant, pièce introuvable, demande ambiguë... (T9.1).
 *
 * <p>Son message est fait pour être lu : il est renvoyé tel quel à l'utilisateur (agent local)
 * ou à Claude, qui peut alors corriger son appel ou poser une question.
 */
public class ArgumentInvalideException extends RuntimeException {

    /**
     * Crée l'exception.
     *
     * @param message l'explication, en français
     */
    public ArgumentInvalideException(String message) {
        super(message);
    }
}
