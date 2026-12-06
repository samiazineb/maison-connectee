package ma.projet.maisonconnectee.scenario;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.simulation.Evenement;

/**
 * Événement publié sur l'EventBus chaque fois qu'un scénario est exécuté (T5.2, T5.4).
 *
 * <p>Grâce au bus (pattern Observer, phase 2), l'interface est prévenue quand un scénario
 * programmé se lance tout seul, sans que le planificateur ait besoin de la connaître.
 *
 * @param scenario    le scénario exécuté
 * @param instant     l'instant simulé de l'exécution
 * @param resultat    le bilan de l'exécution
 * @param automatique {@code true} si lancé par la programmation, {@code false} par l'utilisateur
 */
public record ScenarioExecuteEvenement(Scenario scenario, LocalDateTime instant,
                                       ResultatExecution resultat, boolean automatique) implements Evenement {
}
