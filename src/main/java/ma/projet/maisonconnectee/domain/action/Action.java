package ma.projet.maisonconnectee.domain.action;

import java.util.Set;

import ma.projet.maisonconnectee.domain.Appareil;

/**
 * Une action sur la maison : allumer une lampe, fermer les volets, régler un thermostat...
 * (T5.1).
 *
 * <p>C'est le pattern <b>Command</b> : une demande d'action devient un <b>objet</b>. On peut
 * donc la créer maintenant et l'exécuter plus tard, la ranger dans une liste (un scénario),
 * la déclencher automatiquement (une règle, phase 6) ou la proposer à l'assistant IA
 * (phase 9). Celui qui exécute l'action n'a pas besoin de savoir ce qu'elle fait.
 */
public interface Action {

    /**
     * Exécute l'action sur la maison.
     *
     * @throws IllegalStateException si l'action ne peut pas s'appliquer (appareil retiré...)
     */
    void executer();

    /**
     * Décrit l'action en français, pour l'afficher à l'utilisateur.
     *
     * @return par exemple {@code "Éteindre « Lampe du couloir »"}
     */
    String decrire();

    /**
     * Retourne les appareils que l'action va commander (ajouté en phase 6). Le moteur de règles
     * s'en sert pour repérer deux règles qui se disputent le même appareil (T6.5).
     *
     * <p>Méthode par défaut : une action qui ne la redéfinit pas ne vise aucun appareil connu, et
     * n'entre donc jamais en conflit avec une autre.
     *
     * @return les appareils visés, dans un ensemble non modifiable
     */
    default Set<Appareil> getAppareilsVises() {
        return Set.of();
    }
}
