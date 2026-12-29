package ma.projet.maisonconnectee.ui.composant;

import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.scenario.Programmation;
import ma.projet.maisonconnectee.scenario.ResultatExecution;
import ma.projet.maisonconnectee.scenario.Scenario;
import ma.projet.maisonconnectee.scenario.ScenarioExecuteEvenement;

/**
 * Carte d'un scénario dans l'écran « Scénarios » (T5.3) : son nom, la liste de ses actions,
 * sa programmation (avec un interrupteur pour la suspendre) et un bouton « Activer ».
 *
 * <p>La carte ne lance rien elle-même : elle prévient le contrôleur par des
 * <b>fonctions de rappel</b> ({@link Consumer}), comme un bouton prévient par son
 * {@code onAction}. Elle reste ainsi indépendante de la façon dont on exécute un scénario.
 */
public class CarteScenario extends VBox {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] COULEURS = {"violet", "cyan", "vert", "orange"};

    private final Scenario scenario;
    private final Button boutonActiver = new Button(Messages.t("scenarios.activer"));
    private final Label derniereExecution = new Label(Messages.t("scenarios.jamais"));

    /**
     * Crée la carte.
     *
     * @param scenario   le scénario affiché
     * @param rang       sa position dans la liste (choisit la couleur de la pastille)
     * @param activer    appelé quand on clique sur « Activer »
     * @param supprimer  appelé quand on clique sur « Supprimer »
     */
    public CarteScenario(Scenario scenario, int rang, Consumer<Scenario> activer, Consumer<Scenario> supprimer) {
        this(scenario, rang, activer, null, supprimer);
    }

    /**
     * Crée la carte, avec un bouton « Modifier ». Un bouton dont l'action est {@code null}
     * n'est pas affiché : c'est ainsi qu'on cache « Supprimer » à un habitant.
     *
     * @param scenario   le scénario affiché
     * @param rang       sa position dans la liste (choisit la couleur de la pastille)
     * @param activer    appelé quand on clique sur « Activer »
     * @param modifier   appelé quand on clique sur « Modifier », ou {@code null}
     * @param supprimer  appelé quand on clique sur « Supprimer », ou {@code null}
     */
    public CarteScenario(Scenario scenario, int rang, Consumer<Scenario> activer, Consumer<Scenario> modifier,
                         Consumer<Scenario> supprimer) {
        this.scenario = scenario;
        getStyleClass().addAll("carte", "carte-scenario");

        // En-tête : pastille, nom, nombre d'actions, bouton Activer
        Label pastille = new Label(scenario.getNom().substring(0, 1).toUpperCase());
        pastille.getStyleClass().addAll("pastille", "pastille-" + COULEURS[rang % COULEURS.length]);
        Label nom = new Label(scenario.getNom());
        nom.getStyleClass().add("titre-carte");
        Label nombre = new Label(Messages.t("scenarios.nbActions", scenario.getActions().size()));
        nombre.getStyleClass().add("texte-secondaire");
        VBox titres = new VBox(2, nom, nombre);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        boutonActiver.getStyleClass().add("bouton-principal");
        boutonActiver.setOnAction(e -> activer.accept(scenario));
        HBox entete = new HBox(12, pastille, titres, espace, boutonActiver);
        entete.setAlignment(Pos.CENTER_LEFT);

        // Les actions, dans l'ordre d'exécution
        VBox actions = new VBox(4);
        actions.getStyleClass().add("liste-actions");
        for (Action action : scenario.getActions()) {
            Label ligne = new Label("•  " + Libelles.action(action));
            ligne.getStyleClass().add("ligne-action");
            ligne.setWrapText(true);
            actions.getChildren().add(ligne);
        }

        // Pied : programmation, dernière exécution, suppression
        HBox pied = new HBox(10);
        pied.setAlignment(Pos.CENTER_LEFT);
        pied.getStyleClass().add("pied-scenario");
        scenario.getProgrammation().ifPresentOrElse(p -> {
            Interrupteur interrupteur = new Interrupteur();
            interrupteur.setSelectionne(p.active());
            Label heure = new Label(Messages.t("scenarios.chaqueJour", p.heure().format(HEURE)));
            heure.getStyleClass().add("texte-programmation");
            // Activer / suspendre la programmation sans la perdre (T5.4)
            interrupteur.selectionneProperty().addListener((obs, ancien, actif) ->
                    scenario.getProgrammation().ifPresent(prog -> scenario.setProgrammation(prog.activee(actif))));
            pied.getChildren().addAll(interrupteur, heure);
        }, () -> {
            Label manuel = new Label(Messages.t("scenarios.manuel"));
            manuel.getStyleClass().add("texte-secondaire");
            pied.getChildren().add(manuel);
        });
        Region espacePied = new Region();
        HBox.setHgrow(espacePied, Priority.ALWAYS);
        derniereExecution.getStyleClass().add("texte-secondaire");
        pied.getChildren().addAll(espacePied, derniereExecution);
        if (modifier != null) {
            Button boutonModifier = new Button(Messages.t("commun.modifier"));
            boutonModifier.getStyleClass().addAll("bouton-lien", "bouton-modifier");
            boutonModifier.setOnAction(e -> modifier.accept(scenario));
            pied.getChildren().add(boutonModifier);
        }
        if (supprimer != null) {
            Button boutonSupprimer = new Button(Messages.t("commun.supprimer"));
            boutonSupprimer.getStyleClass().addAll("bouton-lien", "bouton-supprimer");
            boutonSupprimer.setOnAction(e -> supprimer.accept(scenario));
            pied.getChildren().add(boutonSupprimer);
        }

        getChildren().addAll(entete, actions, pied);
    }

    /**
     * Affiche le bilan de la dernière exécution du scénario.
     *
     * @param evenement l'exécution à afficher
     */
    public void afficherExecution(ScenarioExecuteEvenement evenement) {
        ResultatExecution r = evenement.resultat();
        String origine = evenement.automatique() ? Messages.t("scenarios.programme") : "";
        String bilan = r.succes() ? "✓" : "⚠ " + Messages.t("scenarios.nbErreurs", r.erreurs().size());
        derniereExecution.setText(Messages.t("scenarios.activeA", evenement.instant().format(HEURE)) + origine + "  " + bilan);
    }

    /**
     * Retourne le scénario affiché.
     *
     * @return le scénario
     */
    public Scenario getScenario() {
        return scenario;
    }

    /**
     * Retourne la programmation affichée, s'il y en a une (utile pour les tests).
     *
     * @return la programmation actuelle du scénario, ou {@code null}
     */
    public Programmation getProgrammation() {
        return scenario.getProgrammation().orElse(null);
    }

    /**
     * Retourne le bouton « Activer » (utile pour les tests).
     *
     * @return le bouton
     */
    public Button getBoutonActiver() {
        return boutonActiver;
    }

    /**
     * Retourne le texte de la dernière exécution (utile pour les tests).
     *
     * @return le texte affiché
     */
    public String getTexteDerniereExecution() {
        return derniereExecution.getText();
    }
}
