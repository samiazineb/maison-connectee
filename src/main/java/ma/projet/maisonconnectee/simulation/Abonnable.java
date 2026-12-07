package ma.projet.maisonconnectee.simulation;

/**
 * Ce à quoi on peut s'abonner pour recevoir des événements (pattern <b>Observer</b>).
 *
 * <p>Le {@link EventBus} en est un ; un {@link GroupeAbonnements} aussi : il transmet au bus
 * tout en notant les abonnements, pour pouvoir tous les résilier d'un coup.
 */
public interface Abonnable {

    /**
     * S'abonner à un type d'événement.
     *
     * @param type   la classe de l'événement
     * @param abonne l'action à exécuter quand cet événement se produit
     * @param <E>    le type d'événement
     * @return de quoi se désabonner
     */
    <E extends Evenement> Abonnement abonner(Class<E> type, AbonneEvenement<E> abonne);
}
