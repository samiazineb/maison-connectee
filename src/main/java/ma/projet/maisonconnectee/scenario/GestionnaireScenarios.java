package ma.projet.maisonconnectee.scenario;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.simulation.EventBus;

/**
 * La liste des scénarios de la maison, et le seul endroit où on les exécute (T5.2).
 *
 * <p>Qu'un scénario soit lancé par l'utilisateur (bouton « Activer ») ou par sa programmation
 * (T5.4), il passe par {@link #activer}, qui l'exécute puis publie un
 * {@link ScenarioExecuteEvenement} sur le bus. Un seul chemin = un seul comportement.
 *
 * <p>La liste est une {@link CopyOnWriteArrayList} : elle peut être lue par le fil de l'horloge
 * (planificateur) pendant que l'interface y ajoute un scénario, sans erreur.
 */
public class GestionnaireScenarios {

    private static final Logger log = LoggerFactory.getLogger(GestionnaireScenarios.class);

    private final EventBus bus;
    private final List<Scenario> scenarios = new CopyOnWriteArrayList<>();

    /**
     * Crée un gestionnaire sans scénario.
     *
     * @param bus le bus sur lequel annoncer les exécutions
     */
    public GestionnaireScenarios(EventBus bus) {
        this.bus = Objects.requireNonNull(bus);
    }

    /**
     * Ajoute un scénario.
     *
     * @param scenario le scénario
     * @return le scénario ajouté
     * @throws IllegalArgumentException si un scénario porte déjà ce nom
     */
    public Scenario ajouter(Scenario scenario) {
        Objects.requireNonNull(scenario);
        if (trouver(scenario.getNom()).isPresent()) {
            throw new IllegalArgumentException("Un scénario s'appelle déjà « " + scenario.getNom() + " »");
        }
        scenarios.add(scenario);
        return scenario;
    }

    /**
     * Supprime un scénario.
     *
     * @param scenario le scénario
     * @return {@code true} s'il existait
     */
    public boolean supprimer(Scenario scenario) {
        return scenarios.remove(scenario);
    }

    /**
     * Cherche un scénario par son nom (sans tenir compte des majuscules).
     *
     * @param nom le nom recherché
     * @return le scénario, ou vide
     */
    public Optional<Scenario> trouver(String nom) {
        return scenarios.stream().filter(s -> s.getNom().equalsIgnoreCase(nom)).findFirst();
    }

    /**
     * Retourne tous les scénarios, dans l'ordre d'ajout.
     *
     * @return une copie non modifiable
     */
    public List<Scenario> getScenarios() {
        return List.copyOf(scenarios);
    }

    /**
     * Exécute un scénario et annonce son exécution sur le bus.
     *
     * @param scenario    le scénario à lancer
     * @param instant     l'instant simulé
     * @param automatique {@code true} si c'est la programmation qui le lance
     * @return le bilan de l'exécution
     */
    public ResultatExecution activer(Scenario scenario, LocalDateTime instant, boolean automatique) {
        ResultatExecution resultat = scenario.lancer();
        log.info("Scénario « {} » {} à {} : {} action(s) réussie(s), {} erreur(s)", scenario.getNom(),
                automatique ? "déclenché automatiquement" : "activé", instant, resultat.reussies(),
                resultat.erreurs().size());
        bus.publier(new ScenarioExecuteEvenement(scenario, instant, resultat, automatique));
        return resultat;
    }
}
