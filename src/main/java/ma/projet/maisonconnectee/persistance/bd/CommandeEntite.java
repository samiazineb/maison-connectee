package ma.projet.maisonconnectee.persistance.bd;

import java.util.List;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;

/**
 * Une ligne de la table {@code commande} : une action d'un scénario, ou l'action d'une règle
 * (patron Commande). Exactement un des deux propriétaires est rempli.
 *
 * @param id              le numéro (0 avant insertion)
 * @param scenarioId      le scénario propriétaire, ou {@code null}
 * @param regleId         la règle propriétaire, ou {@code null}
 * @param ordre           la position dans le scénario
 * @param type            la sorte de commande
 * @param appareilId      l'appareil visé (APPAREIL, NIVEAU, CONSIGNE)
 * @param pieceId         la pièce visée (ZONE) ; {@code null} = toute la maison
 * @param operation       l'opération (APPAREIL, ZONE)
 * @param valeur          le niveau en % ou la consigne en °C (NIVEAU, CONSIGNE)
 * @param scenarioCibleId le scénario à lancer (SCENARIO)
 * @param types           les types d'appareils visés (ZONE) ; vide = tous
 */
public record CommandeEntite(int id, Integer scenarioId, Integer regleId, int ordre, Type type,
                             Integer appareilId, Integer pieceId, Operation operation, Double valeur,
                             Integer scenarioCibleId, List<TypeAppareil> types) {

    /**
     * Vérifie la cohérence et copie la liste des types.
     */
    public CommandeEntite {
        if ((scenarioId == null) == (regleId == null)) {
            throw new IllegalArgumentException("Une commande appartient à un scénario OU à une règle");
        }
        types = types == null ? List.of() : List.copyOf(types);
    }

    /** Les sortes de commandes. */
    public enum Type {
        /** Une opération sur un appareil (allumer, fermer…). */
        APPAREIL,
        /** Une opération sur tous les appareils d'une pièce ou de la maison. */
        ZONE,
        /** Régler le niveau d'un appareil variable. */
        NIVEAU,
        /** Régler la consigne d'un appareil réglable. */
        CONSIGNE,
        /** Lancer un autre scénario. */
        SCENARIO
    }
}
