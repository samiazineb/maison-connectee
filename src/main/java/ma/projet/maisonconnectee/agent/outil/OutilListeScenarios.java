package ma.projet.maisonconnectee.agent.outil;

import java.util.List;
import java.util.stream.Collectors;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.Scenario;

/** Liste les scénarios de la maison et leurs actions (T9.1). */
public class OutilListeScenarios implements OutilAgent {

    private final GestionnaireScenarios scenarios;

    /**
     * Crée l'outil.
     *
     * @param scenarios les scénarios de la maison
     */
    public OutilListeScenarios(GestionnaireScenarios scenarios) {
        this.scenarios = scenarios;
    }

    @Override
    public String getId() {
        return "lister_scenarios";
    }

    @Override
    public String getDescription() {
        return "Liste les scénarios de la maison, avec leur heure programmée et leurs actions.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of();
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        List<Scenario> liste = scenarios.getScenarios();
        if (liste.isEmpty()) {
            return ResultatOutil.information("Aucun scénario n'est défini.");
        }
        String texte = liste.stream().map(OutilListeScenarios::decrire).collect(Collectors.joining("\n"));
        return ResultatOutil.information(liste.size() + " scénario(s) :\n" + texte);
    }

    private static String decrire(Scenario scenario) {
        String programme = scenario.getProgrammation()
                .filter(p -> p.active())
                .map(p -> ", programmé à " + p.heure())
                .orElse("");
        String actions = scenario.getActions().stream().map(Action::decrire).collect(Collectors.joining(" ; "));
        return "• " + scenario.getNom() + programme + " : " + actions;
    }
}
