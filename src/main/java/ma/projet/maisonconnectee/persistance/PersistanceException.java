package ma.projet.maisonconnectee.persistance;

/**
 * Erreur de lecture ou d'écriture de la sauvegarde (T11.1).
 */
public class PersistanceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param message l'explication, lisible par l'utilisateur
     * @param cause   l'erreur d'origine
     */
    public PersistanceException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Crée l'exception sans cause.
     *
     * @param message l'explication, lisible par l'utilisateur
     */
    public PersistanceException(String message) {
        super(message);
    }
}
