package ma.projet.maisonconnectee.ia;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;

/**
 * Surveille la consommation en continu et annonce chaque nouvelle anomalie (T11.3).
 *
 * <p>Les anomalies sont calculées sur des heures complètes (T8.3) : à chaque fois qu'une heure
 * simulée se termine, la surveillance relance la détection de {@link ServiceIA} et publie un
 * {@link AnomalieDetecteeEvenement} pour chaque épisode qu'elle n'avait pas encore vu. Les
 * écrans n'ont qu'à s'abonner (pattern <b>Observer</b>) pour afficher une notification.
 *
 * <p>À la première détection réussie, les épisodes déjà présents dans l'historique (par
 * exemple ceux d'une sauvegarde rechargée) sont notés sans être annoncés : on ne prévient que
 * de ce qui arrive pendant que l'application tourne.
 */
public class SurveillanceAnomalies {

    private static final Logger log = LoggerFactory.getLogger(SurveillanceAnomalies.class);

    private final ServiceIA ia;
    private final EventBus bus;
    private final Set<LocalDateTime> connus = new HashSet<>();
    private LocalDateTime heureVerifiee;
    private boolean premiereDetection = true;

    /**
     * Crée la surveillance et l'abonne à l'horloge.
     *
     * @param ia  le service d'IA qui sait détecter les anomalies
     * @param bus le bus où l'horloge publie ses battements, et où les anomalies sont annoncées
     */
    public SurveillanceAnomalies(ServiceIA ia, EventBus bus) {
        this.ia = Objects.requireNonNull(ia, "Le service d'IA est obligatoire");
        this.bus = Objects.requireNonNull(bus, "Le bus est obligatoire");
        bus.abonner(TicTacEvenement.class, e -> surTicTac(e.getInstant()));
    }

    /**
     * Vérifie s'il y a de nouvelles anomalies, une fois par heure simulée.
     *
     * @param maintenant l'heure simulée
     * @return les épisodes annoncés lors de cet appel (souvent aucun)
     */
    public synchronized List<ServiceIA.Episode> surTicTac(LocalDateTime maintenant) {
        LocalDateTime heure = maintenant.truncatedTo(ChronoUnit.HOURS);
        if (heure.equals(heureVerifiee)) {
            return List.of();
        }
        heureVerifiee = heure;
        List<ServiceIA.Episode> episodes;
        try {
            episodes = ia.anomalies(maintenant);
        } catch (AnalyseImpossibleException e) {
            return List.of(); // pas encore assez d'historique
        } catch (RuntimeException e) {
            log.warn("Surveillance des anomalies impossible : {}", e.getMessage());
            return List.of();
        }
        List<ServiceIA.Episode> nouveaux = episodes.stream().filter(ep -> connus.add(ep.debut())).toList();
        if (premiereDetection) {
            premiereDetection = false;
            return List.of();
        }
        for (ServiceIA.Episode episode : nouveaux) {
            log.info("Nouvelle anomalie : {} → {}", episode.debut(), episode.fin());
            bus.publier(new AnomalieDetecteeEvenement(episode, maintenant));
        }
        return nouveaux;
    }
}
