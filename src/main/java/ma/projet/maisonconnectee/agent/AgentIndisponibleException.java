package ma.projet.maisonconnectee.agent;

/**
 * Levée quand un agent ne peut pas répondre du tout : Claude sans clé d'API, sans réseau, ou
 * qui renvoie une erreur (T9.3). {@link AgentAvecRepli} la rattrape pour répondre avec l'agent
 * local.
 */
public class AgentIndisponibleException extends RuntimeException {

    /**
     * Crée l'exception.
     *
     * @param message l'explication, lisible par l'utilisateur
     * @param cause   l'erreur d'origine, ou {@code null}
     */
    public AgentIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
