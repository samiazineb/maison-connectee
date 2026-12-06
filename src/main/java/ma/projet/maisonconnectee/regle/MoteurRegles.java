package ma.projet.maisonconnectee.regle;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.Evenement;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;

/**
 * Le moteur de règles (T6.3) : à chaque battement de l'horloge, il évalue toutes les règles et
 * exécute celles dont la condition vient de devenir vraie.
 *
 * <p>Comme le moteur de simulation et le planificateur de scénarios, il ne gère pas le temps : il
 * s'abonne aux {@link TicTacEvenement} de l'{@link EventBus} (pattern Observer). Il est abonné
 * <b>après</b> le moteur de simulation : quand il évalue les règles, les capteurs viennent d'être
 * mis à jour pour ce battement. Chaque règle qui agit est annoncée par un
 * {@link RegleDeclencheeEvenement}.
 *
 * <p><b>Conflits (T6.5).</b> Deux règles peuvent se contredire : « SI mouvement ALORS allumer la
 * lampe » et « SI personne ALORS éteindre la lampe ». Sans précaution, la lampe pourrait clignoter
 * à chaque battement. Le moteur l'évite ainsi :
 * <ol>
 *   <li>les règles prêtes à agir sont exécutées de la plus prioritaire à la moins prioritaire ;</li>
 *   <li>une règle qui agit <b>réserve</b> les appareils qu'elle commande pendant son délai
 *       d'anti-rebond ;</li>
 *   <li>pendant ce temps, une règle de priorité inférieure ou égale qui veut commander l'un de ces
 *       appareils est <b>mise en attente</b> ({@link RegleBloqueeEvenement}) : elle réessaiera aux
 *       battements suivants. Seule une règle strictement plus prioritaire (la sécurité) passe
 *       outre.</li>
 * </ol>
 * Résultat : face à des règles de même priorité, un appareil ne change pas d'état plus souvent
 * qu'une fois par délai d'anti-rebond.
 *
 * <p><b>Multi-thread.</b> L'horloge évalue les règles depuis son fil, pendant que l'interface en
 * ajoute ou en supprime : la liste est une {@link CopyOnWriteArrayList}, et les méthodes qui
 * touchent aux réservations sont {@code synchronized} (une seule à la fois).
 */
public class MoteurRegles {

    private static final Logger log = LoggerFactory.getLogger(MoteurRegles.class);

    /** De la plus prioritaire à la moins prioritaire. Le tri est stable : à priorité égale, ordre d'ajout. */
    private static final Comparator<Regle> PLUS_PRIORITAIRE_D_ABORD =
            Comparator.comparing(Regle::getPriorite).reversed();

    // Un appareil est réservé par la dernière règle qui l'a commandé, jusqu'à la fin de son anti-rebond.
    private record Reservation(Regle regle, LocalDateTime jusqua) {
    }

    private final EventBus bus;
    private final List<Regle> regles = new CopyOnWriteArrayList<>();
    private final Map<Appareil, Reservation> reservations = new HashMap<>(); // protégé par synchronized

    /**
     * Crée le moteur et l'abonne à l'horloge.
     *
     * @param bus le bus où l'horloge publie ses battements, et où le moteur annonce les déclenchements
     */
    public MoteurRegles(EventBus bus) {
        this.bus = Objects.requireNonNull(bus, "Le bus est obligatoire");
        bus.abonner(TicTacEvenement.class, evenement -> evaluer(evenement.getInstant()));
    }

    /**
     * Ajoute une règle. Elle sera évaluée dès le prochain battement.
     *
     * @param regle la règle
     * @return la règle ajoutée
     * @throws IllegalArgumentException si une règle porte déjà ce nom
     */
    public synchronized Regle ajouter(Regle regle) {
        Objects.requireNonNull(regle, "La règle est obligatoire");
        if (trouver(regle.getNom()).isPresent()) {
            throw new IllegalArgumentException("Une règle s'appelle déjà « " + regle.getNom() + " »");
        }
        regles.add(regle);
        return regle;
    }

    /**
     * Supprime une règle et libère les appareils qu'elle avait réservés.
     *
     * @param regle la règle
     * @return {@code true} si elle existait
     */
    public synchronized boolean supprimer(Regle regle) {
        reservations.values().removeIf(reservation -> reservation.regle() == regle);
        return regles.remove(regle);
    }

    /**
     * Cherche une règle par son nom (sans tenir compte des majuscules).
     *
     * @param nom le nom recherché
     * @return la règle, ou vide
     */
    public Optional<Regle> trouver(String nom) {
        return regles.stream().filter(r -> r.getNom().equalsIgnoreCase(nom)).findFirst();
    }

    /**
     * Retourne toutes les règles, dans l'ordre d'ajout.
     *
     * @return une copie non modifiable
     */
    public List<Regle> getRegles() {
        return List.copyOf(regles);
    }

    /**
     * Indique quelle règle réserve un appareil à un instant donné (T6.5).
     *
     * @param appareil l'appareil
     * @param instant  l'instant simulé
     * @return la règle qui a commandé l'appareil et dont l'anti-rebond court encore, ou vide
     */
    public synchronized Optional<Regle> getReservation(Appareil appareil, LocalDateTime instant) {
        Reservation reservation = reservations.get(appareil);
        return reservation != null && instant.isBefore(reservation.jusqua())
                ? Optional.of(reservation.regle()) : Optional.empty();
    }

    /**
     * Évalue toutes les règles à un instant et exécute celles qui doivent agir (T6.3).
     *
     * <p>Appelée automatiquement à chaque battement de l'horloge ; l'interface l'appelle aussi
     * juste après la création d'une règle, pour qu'elle agisse sans attendre.
     *
     * @param instant l'instant simulé
     * @return les règles qui ont agi, dans l'ordre où elles ont agi
     */
    public List<Regle> evaluer(LocalDateTime instant) {
        Objects.requireNonNull(instant, "L'instant est obligatoire");
        List<Regle> executees = new ArrayList<>();
        List<Evenement> annonces = new ArrayList<>();
        synchronized (this) {
            // Les réservations dont l'anti-rebond est écoulé sont libérées.
            reservations.values().removeIf(reservation -> !instant.isBefore(reservation.jusqua()));

            // 1. Quelles règles veulent agir ? Toutes sont évaluées, même désactivées (voir Regle.veutAgir).
            List<Regle> pretes = new ArrayList<>();
            for (Regle regle : regles) {
                try {
                    if (regle.veutAgir(instant)) {
                        pretes.add(regle);
                    }
                } catch (RuntimeException e) {
                    log.warn("Condition de la règle « {} » impossible à évaluer : {}", regle.getNom(), e.getMessage());
                }
            }

            // 2. On les exécute de la plus prioritaire à la moins prioritaire (T6.5).
            pretes.sort(PLUS_PRIORITAIRE_D_ABORD);
            for (Regle regle : pretes) {
                Set<Appareil> appareils = regle.getAction().getAppareilsVises();
                Optional<RegleBloqueeEvenement> blocage = chercherBlocage(regle, appareils, instant);
                if (blocage.isPresent()) {
                    if (regle.noterBlocage(blocage.get())) {
                        log.info("Règle « {} » en attente : « {} » est commandé par « {} »", regle.getNom(),
                                blocage.get().appareil().getNom(), blocage.get().bloquante().getNom());
                        annonces.add(blocage.get());
                    }
                    continue;
                }
                annonces.add(executer(regle, appareils, instant));
                executees.add(regle);
            }
        }
        // On prévient les abonnés une fois le verrou rendu : un abonné lent ne bloque pas le moteur.
        annonces.forEach(bus::publier);
        return executees;
    }

    // Un appareil visé est-il réservé par une autre règle au moins aussi prioritaire ?
    private Optional<RegleBloqueeEvenement> chercherBlocage(Regle regle, Set<Appareil> appareils,
                                                           LocalDateTime instant) {
        for (Appareil appareil : appareils) {
            Reservation reservation = reservations.get(appareil);
            if (reservation != null && reservation.regle() != regle
                    && !regle.getPriorite().depasse(reservation.regle().getPriorite())) {
                return Optional.of(new RegleBloqueeEvenement(regle, reservation.regle(), appareil, instant));
            }
        }
        return Optional.empty();
    }

    // Exécute l'action ; une erreur (appareil retiré...) est annoncée mais n'arrête pas le moteur.
    private RegleDeclencheeEvenement executer(Regle regle, Set<Appareil> appareils, LocalDateTime instant) {
        regle.noterDeclenchement(instant);
        try {
            regle.getAction().executer();
        } catch (RuntimeException e) {
            String erreur = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            log.warn("Règle « {} » : l'action « {} » a échoué : {}", regle.getNom(), regle.getAction().decrire(), erreur);
            return new RegleDeclencheeEvenement(regle, instant, erreur);
        }
        LocalDateTime jusqua = instant.plus(regle.getAntiRebond());
        for (Appareil appareil : appareils) {
            reservations.put(appareil, new Reservation(regle, jusqua));
        }
        log.info("Règle « {} » déclenchée à {} : {}", regle.getNom(), instant, regle.getAction().decrire());
        return new RegleDeclencheeEvenement(regle, instant, null);
    }
}
