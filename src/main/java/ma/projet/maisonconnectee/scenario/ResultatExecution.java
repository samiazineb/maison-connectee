package ma.projet.maisonconnectee.scenario;

import java.util.List;

/**
 * Bilan de l'exécution d'un scénario (T5.2).
 *
 * <p>Un {@code record} Java : une petite classe <b>immuable</b> dont le constructeur, les
 * accesseurs, {@code equals}, {@code hashCode} et {@code toString} sont écrits automatiquement.
 *
 * @param reussies nombre d'actions exécutées sans erreur
 * @param erreurs  description des actions qui ont échoué
 */
public record ResultatExecution(int reussies, List<String> erreurs) {

    /** Copie la liste : le bilan ne peut plus être modifié après coup. */
    public ResultatExecution {
        erreurs = List.copyOf(erreurs);
    }

    /**
     * Indique si toutes les actions ont réussi.
     *
     * @return {@code true} s'il n'y a eu aucune erreur
     */
    public boolean succes() {
        return erreurs.isEmpty();
    }
}
