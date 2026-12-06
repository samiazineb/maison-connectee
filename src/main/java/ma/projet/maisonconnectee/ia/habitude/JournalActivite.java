package ma.projet.maisonconnectee.ia.habitude;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capteur.Capteur;
import ma.projet.maisonconnectee.domain.capteur.CapteurMouvement;
import ma.projet.maisonconnectee.regle.RegleDeclencheeEvenement;
import ma.projet.maisonconnectee.scenario.ScenarioExecuteEvenement;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;

/**
 * Le journal des habitudes de la maison : qui allume ou éteint quoi, quand, et les passages
 * détectés dans chaque pièce (T8.5).
 *
 * <p>À chaque battement de l'horloge, il compare l'état des appareils à celui du battement
 * précédent. Chaque changement est noté avec son <b>origine</b> :
 * <ul>
 *   <li>{@link Origine#REGLE} ou {@link Origine#SCENARIO} si une règle ou un scénario vient de
 *       viser cet appareil (le journal écoute leurs événements sur le bus) ;</li>
 *   <li>{@link Origine#MANUELLE} sinon : c'est l'utilisateur qui l'a fait, depuis l'écran.</li>
 * </ul>
 * Seuls les gestes de l'utilisateur forment des habitudes : refaire ce qu'une règle fait déjà
 * n'apprendrait rien.
 *
 * <p>Il doit être abonné à l'horloge <b>après</b> le moteur de règles, pour connaître les
 * appareils visés par les règles du battement avant de regarder ce qui a changé. Il garde
 * {@link #CONSERVATION 14 jours} d'activité.
 */
public class JournalActivite {

    /** Durée pendant laquelle l'activité est gardée. */
    public static final Duration CONSERVATION = Duration.ofDays(14);

    /** Qui est à l'origine d'un changement. */
    public enum Origine {
        /** L'utilisateur, depuis l'interface. */
        MANUELLE("à la main"),
        /** Une règle d'automatisation (phase 6). */
        REGLE("par une règle"),
        /** Un scénario (phase 5), lancé à la main ou programmé. */
        SCENARIO("par un scénario");

        private final String libelle;

        Origine(String libelle) {
            this.libelle = libelle;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    /**
     * Un changement d'état d'un appareil.
     *
     * @param instant   le battement où le changement a été vu
     * @param appareil  l'appareil
     * @param operation ce qui s'est passé, par exemple {@link Operation#ALLUMER}
     * @param origine   qui l'a fait
     */
    public record Changement(LocalDateTime instant, Appareil appareil, Operation operation, Origine origine) {
    }

    private final Maison maison;
    private final LocalDateTime debut;
    private LocalDateTime dernierInstant;
    private final Map<Appareil, Operation> etats = new HashMap<>();
    private final Map<Appareil, Origine> marques = new HashMap<>();
    private final List<Changement> changements = new ArrayList<>();
    // Pour chaque pièce, les battements où un mouvement y a été détecté.
    private final Map<Piece, NavigableSet<LocalDateTime>> mouvements = new HashMap<>();

    /**
     * Crée le journal et l'abonne au bus. À créer <b>après</b> le moteur de règles.
     *
     * @param maison la maison à observer
     * @param bus    le bus de l'application
     * @param debut  l'instant simulé de départ
     */
    public JournalActivite(Maison maison, EventBus bus, LocalDateTime debut) {
        this.maison = Objects.requireNonNull(maison);
        this.debut = Objects.requireNonNull(debut);
        this.dernierInstant = debut;
        maison.getAppareils().forEach(a -> etatDe(a).ifPresent(e -> etats.put(a, e)));
        bus.abonner(RegleDeclencheeEvenement.class, e -> {
            if (e.reussie()) {
                marquer(e.regle().getAction().getAppareilsVises(), Origine.REGLE);
            }
        });
        bus.abonner(ScenarioExecuteEvenement.class, e -> marquer(e.scenario().getAppareilsVises(), Origine.SCENARIO));
        bus.abonner(TicTacEvenement.class, e -> observer(e.getInstant()));
    }

    /**
     * Donne l'état « observable » d'un appareil, sous la forme de l'opération qui y mène.
     *
     * @param appareil l'appareil
     * @return ALLUMER / ETEINDRE pour un appareil qui s'allume, OUVRIR / FERMER pour un volet,
     *         VERROUILLER / DEVERROUILLER pour une serrure ; vide pour un capteur
     */
    public static Optional<Operation> etatDe(Appareil appareil) {
        if (appareil instanceof Capteur<?>) {
            return Optional.empty();
        }
        if (appareil instanceof Allumable allumable) {
            return Optional.of(allumable.estAllume() ? Operation.ALLUMER : Operation.ETEINDRE);
        }
        if (appareil instanceof Volet volet) {
            return Optional.of(volet.estFerme() ? Operation.FERMER : Operation.OUVRIR);
        }
        if (appareil instanceof Serrure serrure) {
            return Optional.of(serrure.estVerrouillee() ? Operation.VERROUILLER : Operation.DEVERROUILLER);
        }
        return Optional.empty();
    }

    // Les appareils qu'une règle ou un scénario vient de viser : leurs prochains changements leur sont attribués.
    private synchronized void marquer(Collection<Appareil> appareils, Origine origine) {
        appareils.forEach(a -> marques.put(a, origine));
    }

    /**
     * Note ce qui a changé depuis le battement précédent. Appelé à chaque battement de l'horloge.
     *
     * @param instant l'instant simulé du battement
     */
    public synchronized void observer(LocalDateTime instant) {
        if (!instant.isAfter(dernierInstant)) {
            return;
        }
        for (Appareil appareil : maison.getAppareils()) {
            Optional<Operation> etat = etatDe(appareil);
            if (etat.isEmpty()) {
                continue;
            }
            Operation avant = etats.put(appareil, etat.get());
            if (avant != null && avant != etat.get()) {
                changements.add(new Changement(instant, appareil, etat.get(),
                        marques.getOrDefault(appareil, Origine.MANUELLE)));
            }
        }
        marques.clear();
        for (Piece piece : maison.getPieces()) {
            if (piece.getAppareils(CapteurMouvement.class).stream().anyMatch(CapteurMouvement::mouvementDetecte)) {
                mouvements.computeIfAbsent(piece, p -> new TreeSet<>()).add(instant);
            }
        }
        // On oublie ce qui est trop ancien : la mémoire reste bornée même après des semaines simulées.
        LocalDateTime limite = instant.minus(CONSERVATION);
        changements.removeIf(c -> c.instant().isBefore(limite));
        mouvements.values().forEach(m -> m.headSet(limite).clear());
        dernierInstant = instant;
    }

    /**
     * Retourne les changements d'une période, dans l'ordre chronologique.
     *
     * @param debut début de la période (compris)
     * @param fin   fin de la période (exclue)
     * @return une copie
     */
    public synchronized List<Changement> changements(LocalDateTime debut, LocalDateTime fin) {
        return changements.stream()
                .filter(c -> !c.instant().isBefore(debut) && c.instant().isBefore(fin))
                .toList();
    }

    /**
     * Indique si une pièce a un capteur de mouvement (on sait alors si elle est occupée).
     *
     * @param piece la pièce
     * @return {@code true} si elle est surveillée
     */
    public boolean estSurveillee(Piece piece) {
        return !piece.getAppareils(CapteurMouvement.class).isEmpty();
    }

    /**
     * Retourne le dernier mouvement détecté dans une pièce avant un instant.
     *
     * @param piece      la pièce
     * @param auPlusTard l'instant limite (compris)
     * @return le battement de la détection, ou vide si aucun mouvement n'a été vu
     */
    public synchronized Optional<LocalDateTime> dernierMouvement(Piece piece, LocalDateTime auPlusTard) {
        NavigableSet<LocalDateTime> detections = mouvements.get(piece);
        return detections == null ? Optional.empty() : Optional.ofNullable(detections.floor(auPlusTard));
    }

    /**
     * Retourne depuis combien de temps aucun mouvement n'a été détecté dans une pièce.
     *
     * @param piece   la pièce
     * @param instant l'instant de la question
     * @return la durée (depuis le début du journal si aucun mouvement n'a été vu), ou vide si la
     *         pièce n'a pas de capteur de mouvement
     */
    public synchronized Optional<Duration> sansMouvementDepuis(Piece piece, LocalDateTime instant) {
        if (!estSurveillee(piece)) {
            return Optional.empty();
        }
        LocalDateTime dernier = dernierMouvement(piece, instant).orElse(debut);
        return Optional.of(Duration.between(dernier, instant));
    }

    /**
     * Retourne depuis combien de temps un appareil fonctionne sans interruption.
     *
     * @param appareil l'appareil
     * @param instant  l'instant de la question
     * @return la durée depuis son dernier allumage (depuis le début du journal s'il était déjà
     *         allumé), ou zéro s'il est éteint
     */
    public synchronized Duration enMarcheDepuis(Appareil appareil, LocalDateTime instant) {
        if (appareil.getEtat() != EtatAppareil.ALLUME) {
            return Duration.ZERO;
        }
        for (int i = changements.size() - 1; i >= 0; i--) {
            Changement c = changements.get(i);
            if (c.appareil().equals(appareil) && !c.instant().isAfter(instant)) {
                return Duration.between(c.instant(), instant);
            }
        }
        return Duration.between(debut, instant);
    }

    /**
     * Retourne l'instant où le journal a commencé.
     *
     * @return l'instant simulé de départ
     */
    public LocalDateTime getDebut() {
        return debut;
    }

    /**
     * Retourne l'instant du dernier battement observé.
     *
     * @return l'instant simulé
     */
    public synchronized LocalDateTime getDernierInstant() {
        return dernierInstant;
    }
}
