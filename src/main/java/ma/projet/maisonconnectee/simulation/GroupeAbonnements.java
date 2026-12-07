package ma.projet.maisonconnectee.simulation;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Groupe d'abonnements au bus, que l'on résilie tous ensemble (phase 11).
 *
 * <p>Les écrans s'abonnent au bus à travers ce groupe. Quand l'interface est reconstruite
 * (changement de langue, retour à la maison de démonstration), {@link #toutResilier()} coupe
 * les abonnements des anciens écrans en une fois.
 */
public class GroupeAbonnements implements Abonnable {

    private final Abonnable source;
    private final List<Abonnement> abonnements = new CopyOnWriteArrayList<>();

    /**
     * Crée un groupe vide.
     *
     * @param source le bus (ou un autre groupe) qui reçoit vraiment les abonnements
     */
    public GroupeAbonnements(Abonnable source) {
        this.source = Objects.requireNonNull(source, "La source est obligatoire");
    }

    @Override
    public <E extends Evenement> Abonnement abonner(Class<E> type, AbonneEvenement<E> abonne) {
        Abonnement abonnement = source.abonner(type, abonne);
        abonnements.add(abonnement);
        return () -> {
            abonnement.resilier();
            abonnements.remove(abonnement);
        };
    }

    /** Résilie tous les abonnements du groupe. Le groupe peut ensuite resservir. */
    public void toutResilier() {
        for (Abonnement abonnement : abonnements) {
            abonnement.resilier();
        }
        abonnements.clear();
    }

    /**
     * Retourne le nombre d'abonnements en cours.
     *
     * @return le nombre d'abonnements non résiliés
     */
    public int taille() {
        return abonnements.size();
    }
}
