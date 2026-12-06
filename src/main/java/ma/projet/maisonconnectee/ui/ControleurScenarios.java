package ma.projet.maisonconnectee.ui;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.Scenario;
import ma.projet.maisonconnectee.scenario.ScenarioExecuteEvenement;
import ma.projet.maisonconnectee.ui.composant.CarteScenario;
import ma.projet.maisonconnectee.ui.composant.CreateurScenario;

/**
 * Contrôleur de l'écran « Scénarios » (T5.3).
 *
 * <p>Il affiche une {@link CarteScenario} par scénario, avec son bouton « Activer », et le
 * formulaire {@link CreateurScenario} pour en créer un nouveau. Il s'abonne au
 * {@link ScenarioExecuteEvenement} : quand un scénario programmé se lance tout seul (T5.4),
 * sa carte et le bandeau de message se mettent à jour.
 */
public class ControleurScenarios implements EcranRafraichissable {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final ContexteApplication contexte;
    private final GestionnaireScenarios gestionnaire;
    private final Map<Scenario, CarteScenario> cartes = new LinkedHashMap<>();
    // Dernière exécution de chaque scénario : réaffichée quand on recrée les cartes.
    private final Map<Scenario, ScenarioExecuteEvenement> dernieresExecutions = new HashMap<>();
    private CreateurScenario createur;

    @FXML
    private VBox listeScenarios;
    @FXML
    private VBox zoneCreateur;
    @FXML
    private Button boutonNouveau;
    @FXML
    private Label message;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurScenarios(ContexteApplication contexte) {
        this.contexte = contexte;
        this.gestionnaire = contexte.getScenarios();
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        createur = new CreateurScenario(contexte.getMaison(), this::enregistrer, () -> afficherCreateur(false));
        zoneCreateur.getChildren().add(createur);
        afficherCreateur(false);
        boutonNouveau.setOnAction(e -> afficherCreateur(!zoneCreateur.isVisible()));
        message.setManaged(false);
        message.setVisible(false);

        // Un scénario programmé est lancé par le fil de l'horloge : on revient sur le fil JavaFX.
        contexte.getBus().abonner(ScenarioExecuteEvenement.class, e -> Platform.runLater(() -> surExecution(e)));
        rafraichir();
    }

    /** Recrée les cartes (un scénario a pu être ajouté ou supprimé). */
    @Override
    public void rafraichir() {
        cartes.clear();
        listeScenarios.getChildren().clear();
        List<Scenario> scenarios = gestionnaire.getScenarios();
        if (scenarios.isEmpty()) {
            Label vide = new Label("Aucun scénario. Cliquez sur « + Nouveau scénario » pour en créer un.");
            vide.getStyleClass().add("texte-secondaire");
            listeScenarios.getChildren().add(vide);
        }
        for (int i = 0; i < scenarios.size(); i++) {
            Scenario scenario = scenarios.get(i);
            CarteScenario carte = new CarteScenario(scenario, i, this::activer, this::supprimer);
            ScenarioExecuteEvenement derniere = dernieresExecutions.get(scenario);
            if (derniere != null) {
                carte.afficherExecution(derniere);
            }
            cartes.put(scenario, carte);
            listeScenarios.getChildren().add(carte);
        }
    }

    // Bouton « Activer » : exécution immédiate, à l'heure simulée actuelle (T5.2).
    private void activer(Scenario scenario) {
        gestionnaire.activer(scenario, contexte.getHorloge().maintenant(), false);
    }

    private void supprimer(Scenario scenario) {
        gestionnaire.supprimer(scenario);
        dernieresExecutions.remove(scenario);
        rafraichir();
    }

    // Appelé par le formulaire ; une IllegalArgumentException (nom déjà pris) y sera affichée.
    private void enregistrer(Scenario scenario) {
        gestionnaire.ajouter(scenario);
        afficherCreateur(false);
        rafraichir();
        afficherMessage("Scénario « " + scenario.getNom() + " » créé avec "
                + scenario.getActions().size() + " action(s).");
    }

    private void surExecution(ScenarioExecuteEvenement evenement) {
        dernieresExecutions.put(evenement.scenario(), evenement);
        CarteScenario carte = cartes.get(evenement.scenario());
        if (carte != null) {
            carte.afficherExecution(evenement);
        }
        int erreurs = evenement.resultat().erreurs().size();
        afficherMessage((evenement.automatique() ? "⏰  " : "✓  ") + "« " + evenement.scenario().getNom() + " » "
                + (evenement.automatique() ? "lancé automatiquement" : "activé") + " à "
                + evenement.instant().format(HEURE) + " : " + evenement.resultat().reussies() + " action(s) exécutée(s)"
                + (erreurs > 0 ? ", " + erreurs + " erreur(s)" : "") + ".");
    }

    private void afficherCreateur(boolean visible) {
        zoneCreateur.setVisible(visible);
        zoneCreateur.setManaged(visible);
        boutonNouveau.setText(visible ? "Fermer" : "+  Nouveau scénario");
    }

    private void afficherMessage(String texte) {
        message.setText(texte);
        message.setManaged(true);
        message.setVisible(true);
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne la carte affichée pour un scénario.
     *
     * @param scenario le scénario
     * @return sa carte, ou {@code null} s'il n'est pas affiché
     */
    public CarteScenario carteDe(Scenario scenario) {
        return cartes.get(scenario);
    }

    /**
     * Retourne le formulaire de création.
     *
     * @return le créateur de scénario
     */
    public CreateurScenario getCreateur() {
        return createur;
    }

    /** Clique sur « + Nouveau scénario ». */
    public void ouvrirCreateur() {
        afficherCreateur(true);
    }

    /**
     * Retourne le texte du bandeau de message.
     *
     * @return le message affiché
     */
    public String getMessage() {
        return message.getText();
    }
}
