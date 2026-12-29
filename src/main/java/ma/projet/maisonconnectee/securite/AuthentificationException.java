package ma.projet.maisonconnectee.securite;

/**
 * Levée quand la connexion est refusée : identifiant inconnu, mot de passe faux, compte
 * désactivé ou bloqué. Le message est prêt à être affiché sur l'écran de connexion.
 */
public class AuthentificationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param message le message à afficher
     */
    public AuthentificationException(String message) {
        super(message);
    }
}
