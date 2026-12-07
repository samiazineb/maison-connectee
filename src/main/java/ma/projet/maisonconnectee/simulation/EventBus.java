package ma.projet.maisonconnectee.simulation;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * EventBus : le "bus de messages" de la maison connectée (T2.2).
 *
 * C'est le CŒUR de l'interopérabilité : au lieu que les objets s'appellent
 * directement, ils communiquent par des ÉVÉNEMENTS.
 *   - un objet PUBLIE un événement (ex. « il est 20h », « mouvement détecté »)
 *   - les objets ABONNÉS à ce type d'événement sont prévenus automatiquement
 *
 * ➜ C'est une mise en œuvre du patron de conception OBSERVER.
 *   Plus tard : les capteurs publieront, les règles s'abonneront, etc.
 *
 * Cette classe est sûre en multi-thread (l'horloge publie depuis son propre
 * fil d'exécution).
 */
public class EventBus implements Abonnable {

    private static final Logger log = LoggerFactory.getLogger(EventBus.class);

    // Pour chaque TYPE d'événement -> la liste de ses abonnés.
    private final Map<Class<?>, List<AbonneEvenement<?>>> abonnes = new ConcurrentHashMap<>();

    /**
     * S'abonner à un type d'événement.
     *
     * @param type   la classe de l'événement (ex. {@code TicTacEvenement.class})
     * @param abonne l'action à exécuter quand cet événement se produit
     * @param <E>    le type d'événement
     * @return de quoi se désabonner plus tard (phase 11 : quand un écran est reconstruit)
     */
    @Override
    public <E extends Evenement> Abonnement abonner(Class<E> type, AbonneEvenement<E> abonne) {
        List<AbonneEvenement<?>> liste = abonnes.computeIfAbsent(type, cle -> new CopyOnWriteArrayList<>());
        liste.add(abonne);
        log.debug("Nouvel abonné pour l'événement {}", type.getSimpleName());
        return () -> liste.remove(abonne);
    }

    /**
     * Publier un événement : TOUS les abonnés à ce type sont prévenus.
     *
     * @param evenement l'événement à diffuser
     * @param <E>       le type d'événement
     */
    @SuppressWarnings("unchecked")
    public <E extends Evenement> void publier(E evenement) {
        List<AbonneEvenement<?>> liste = abonnes.get(evenement.getClass());
        if (liste == null) {
            return; // personne n'écoute ce type d'événement
        }
        for (AbonneEvenement<?> abonne : liste) {
            // Cast sûr : sous une classe donnée, on n'a rangé que des abonnés du bon type.
            ((AbonneEvenement<E>) abonne).surEvenement(evenement);
        }
    }
}
