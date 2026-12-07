package ma.projet.maisonconnectee.simulation;

/**
 * Un abonnement au bus d'événements, que l'on peut résilier (phase 11).
 *
 * <p>Utile quand un abonné disparaît avant la fin de l'application : par exemple les écrans,
 * reconstruits quand on change de langue. Sans résiliation, les anciens écrans continueraient
 * à recevoir les battements de l'horloge pour rien.
 */
@FunctionalInterface
public interface Abonnement {

    /** Arrête de recevoir les événements. Sans effet si c'est déjà fait. */
    void resilier();
}
