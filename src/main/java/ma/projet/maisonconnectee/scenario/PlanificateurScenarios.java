package ma.projet.maisonconnectee.scenario;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;

/**
 * Lance les scénarios programmés à leur heure (T5.4).
 *
 * <p>Il s'abonne aux battements de l'horloge de simulation (phase 2) sur l'{@link EventBus} :
 * à chaque battement, il regarde si l'heure d'un scénario est passée depuis le battement
 * précédent, et si oui il le fait exécuter par le {@link GestionnaireScenarios}. Comme le
 * moteur de simulation, il ne gère pas le temps lui-même : il <b>réagit</b> à l'horloge.
 */
public class PlanificateurScenarios {

    private final GestionnaireScenarios gestionnaire;
    private LocalDateTime dernierInstant;

    /**
     * Crée le planificateur et l'abonne à l'horloge.
     *
     * @param gestionnaire   les scénarios à surveiller
     * @param bus            le bus où l'horloge publie ses battements
     * @param instantInitial l'instant simulé de départ
     */
    public PlanificateurScenarios(GestionnaireScenarios gestionnaire, EventBus bus, LocalDateTime instantInitial) {
        this.gestionnaire = gestionnaire;
        this.dernierInstant = instantInitial;
        bus.abonner(TicTacEvenement.class, this::surTicTac);
    }

    private void surTicTac(TicTacEvenement evenement) {
        LocalDateTime maintenant = evenement.getInstant();
        LocalDateTime avant = dernierInstant;
        dernierInstant = maintenant;
        for (Scenario scenario : gestionnaire.getScenarios()) {
            scenario.getProgrammation()
                    .filter(p -> p.doitSeDeclencher(avant, maintenant))
                    .ifPresent(p -> gestionnaire.activer(scenario, maintenant, true));
        }
    }
}
