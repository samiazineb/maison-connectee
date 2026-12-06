package ma.projet.maisonconnectee.ia;

/**
 * Levée quand un modèle d'IA ne peut pas répondre (T8.1).
 *
 * <p>Deux causes possibles, traitées de la même façon par l'interface graphique (qui affiche
 * simplement le message) :
 * <ul>
 *   <li>il n'y a pas encore assez de données, par exemple moins de 24 h d'historique ;</li>
 *   <li>un modèle distant (phase 12) ne répond pas.</li>
 * </ul>
 * C'est une exception <b>non vérifiée</b> : elle fait partie du contrat des interfaces de l'IA
 * sans obliger chaque appel à un {@code try / catch}.
 */
public class AnalyseImpossibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param message l'explication, affichée telle quelle à l'utilisateur
     */
    public AnalyseImpossibleException(String message) {
        super(message);
    }
}
