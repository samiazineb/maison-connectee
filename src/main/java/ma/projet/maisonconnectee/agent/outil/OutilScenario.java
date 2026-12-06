package ma.projet.maisonconnectee.agent.outil;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.ArgumentInvalideException;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResolveurCibles;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.agent.Texte;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.ResultatExecution;
import ma.projet.maisonconnectee.scenario.Scenario;

/**
 * Active un scénario de la maison par son nom (T9.1). Le nom peut être approximatif :
 * « cinéma » trouve « Soirée cinéma ».
 */
public class OutilScenario implements OutilAgent {

    private final GestionnaireScenarios scenarios;
    private final Supplier<LocalDateTime> horloge;

    /**
     * Crée l'outil.
     *
     * @param scenarios les scénarios de la maison
     * @param horloge   l'heure simulée
     */
    public OutilScenario(GestionnaireScenarios scenarios, Supplier<LocalDateTime> horloge) {
        this.scenarios = scenarios;
        this.horloge = horloge;
    }

    @Override
    public String getId() {
        return "activer_scenario";
    }

    @Override
    public String getDescription() {
        return "Active un scénario existant (plusieurs actions d'un coup). Utiliser lister_scenarios "
                + "pour connaître les scénarios et leurs actions.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of(ParametreOutil.texte("nom", "Nom du scénario, par exemple « Bonne nuit ».", true));
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        String nom = arguments.texte("nom").orElseThrow(() -> new ArgumentInvalideException("Quel scénario ?"));
        Scenario scenario = trouver(nom).orElseThrow(() -> new ArgumentInvalideException(
                "Je ne connais pas de scénario « " + nom + " ». Scénarios : "
                        + ResolveurCibles.noms(scenarios.getScenarios().stream().map(Scenario::getNom).toList()) + "."));
        ResultatExecution resultat = scenarios.activer(scenario, horloge.get(), false);
        String actions = String.join(" ; ", scenario.getActions().stream().map(Action::decrire).toList());
        String message = "Scénario « " + scenario.getNom() + " » activé (" + actions + ").";
        if (!resultat.succes()) {
            message += " Erreurs : " + String.join(" ; ", resultat.erreurs()) + ".";
        }
        return ResultatOutil.action(message);
    }

    /**
     * Cherche un scénario par son nom exact, sinon par les mots de son nom.
     *
     * @param nom le nom, éventuellement approximatif
     * @return le scénario, ou vide
     */
    public Optional<Scenario> trouver(String nom) {
        Optional<Scenario> exact = scenarios.trouver(nom.strip());
        if (exact.isPresent()) {
            return exact;
        }
        List<String> mots = Texte.mots(Texte.normaliser(nom));
        return scenarios.getScenarios().stream()
                .filter(s -> Texte.motsUtiles(s.getNom()).stream().anyMatch(m -> Texte.contientMot(mots, m)))
                .findFirst();
    }
}
