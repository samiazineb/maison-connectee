package ma.projet.maisonconnectee.agent;

import java.util.Objects;

/**
 * Ce qu'un outil de l'agent a fait (T9.1).
 *
 * @param succes  {@code true} si l'outil a réussi
 * @param action  {@code true} s'il a changé quelque chose dans la maison (sinon il a seulement
 *                répondu à une question)
 * @param message le compte rendu en français, par exemple « Allumé : Lampe de bureau » ;
 *                c'est aussi ce que Claude reçoit en retour de son appel
 */
public record ResultatOutil(boolean succes, boolean action, String message) {

    /** Vérifie le message. */
    public ResultatOutil {
        Objects.requireNonNull(message);
    }

    /**
     * Un outil qui a agi sur la maison.
     *
     * @param message le compte rendu
     * @return le résultat
     */
    public static ResultatOutil action(String message) {
        return new ResultatOutil(true, true, message);
    }

    /**
     * Un outil qui a seulement donné une information.
     *
     * @param message l'information
     * @return le résultat
     */
    public static ResultatOutil information(String message) {
        return new ResultatOutil(true, false, message);
    }

    /**
     * Un outil qui a échoué.
     *
     * @param message l'explication
     * @return le résultat
     */
    public static ResultatOutil echec(String message) {
        return new ResultatOutil(false, false, message);
    }
}
