package ma.projet.maisonconnectee.ui.composant;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.domain.action.FabriqueActions;
import ma.projet.maisonconnectee.domain.action.FabriqueActions.ModeleAction;
import ma.projet.maisonconnectee.domain.action.FabriqueActions.Parametre;
import ma.projet.maisonconnectee.scenario.Programmation;
import ma.projet.maisonconnectee.scenario.Scenario;

/**
 * Formulaire de création d'un scénario (T5.3).
 *
 * <p>On donne un nom, puis on ajoute des actions une par une : on choisit une <b>cible</b>
 * (toute la maison, une pièce ou un appareil), puis une <b>action</b> parmi celles que la
 * {@link FabriqueActions} propose pour cette cible, et si besoin une <b>valeur</b> (niveau,
 * consigne). On peut enfin programmer le scénario à une heure de la journée (T5.4).
 */
public class CreateurScenario extends VBox {

    /**
     * Une cible proposée dans la liste déroulante, avec le texte à afficher.
     *
     * @param element l'appareil, la pièce ou la maison
     * @param libelle le texte affiché
     */
    public record Cible(ElementMaison element, String libelle) {
        @Override
        public String toString() {
            return libelle;
        }
    }

    private final TextField champNom = new TextField();
    private final ComboBox<Cible> choixCible = new ComboBox<>();
    private final ComboBox<ModeleAction> choixAction = new ComboBox<>();
    private final Spinner<Double> choixValeur = new Spinner<>();
    private final Label unite = new Label();
    private final VBox brouillon = new VBox(6);
    private final CheckBox programmer = new CheckBox(Messages.t("createur.programmer"));
    private final Spinner<Integer> choixHeure = new Spinner<>(0, 23, 22);
    private final Spinner<Integer> choixMinute = new Spinner<>(0, 55, 0, 5);
    private final Label erreur = new Label();
    private final List<Action> actions = new ArrayList<>();
    private final Consumer<Scenario> surEnregistrement;
    private final Label titre = new Label(Messages.t("createur.nouveauScenario"));
    // Le scénario en cours de modification, ou null pour une création.
    private Scenario enModification;

    /**
     * Crée le formulaire.
     *
     * @param maison            la maison dont on propose les pièces et appareils
     * @param surEnregistrement reçoit le scénario créé ; s'il lève une
     *                          {@link IllegalArgumentException} (nom déjà pris...), son
     *                          message est affiché et le formulaire reste ouvert
     * @param surAnnulation     appelé quand on clique sur « Annuler »
     */
    public CreateurScenario(Maison maison, Consumer<Scenario> surEnregistrement, Runnable surAnnulation) {
        this.surEnregistrement = surEnregistrement;
        getStyleClass().addAll("carte", "createur-scenario");

        titre.getStyleClass().add("titre-carte");
        champNom.setPromptText(Messages.t("createur.nomScenario"));

        // 1. Cible → 2. action → 3. valeur éventuelle
        choixCible.getItems().setAll(cibles(maison));
        choixCible.setPromptText(Messages.t("createur.cible"));
        choixCible.setVisibleRowCount(14);
        choixCible.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(choixCible, Priority.ALWAYS);
        // Dans la liste, les appareils sont décalés sous leur pièce ; une fois choisis, on
        // affiche leur nom sans ce décalage.
        choixCible.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Cible cible, boolean vide) {
                super.updateItem(cible, vide);
                setText(vide || cible == null ? choixCible.getPromptText() : cible.libelle().strip());
            }
        });
        choixAction.setPromptText(Messages.t("createur.action"));
        choixAction.setConverter(Libelles.convertisseurModeles());
        choixAction.setPrefWidth(230);
        choixValeur.setPrefWidth(100);
        choixValeur.setMinWidth(90);
        choixValeur.setEditable(true);
        unite.setMinWidth(Region.USE_PREF_SIZE);
        choixCible.valueProperty().addListener((obs, ancienne, cible) -> surChangementCible(cible));
        choixAction.valueProperty().addListener((obs, ancienne, modele) -> surChangementAction(modele));
        surChangementAction(null);
        Button ajouterAction = new Button(Messages.t("createur.ajouterAction"));
        ajouterAction.getStyleClass().add("bouton-secondaire");
        ajouterAction.setOnAction(e -> ajouterAction());
        ajouterAction.disableProperty().bind(choixAction.valueProperty().isNull());
        ajouterAction.setMinWidth(Region.USE_PREF_SIZE);
        HBox ligneAction = new HBox(10, choixCible, choixAction, choixValeur, unite, ajouterAction);
        ligneAction.setAlignment(Pos.CENTER_LEFT);

        brouillon.getStyleClass().add("liste-actions");
        afficherBrouillon();

        // Programmation (T5.4)
        choixHeure.setPrefWidth(80);
        choixMinute.setPrefWidth(80);
        choixHeure.disableProperty().bind(programmer.selectedProperty().not());
        choixMinute.disableProperty().bind(programmer.selectedProperty().not());
        HBox ligneProgrammation = new HBox(8, programmer, choixHeure, new Label(":"), choixMinute);
        ligneProgrammation.setAlignment(Pos.CENTER_LEFT);

        erreur.getStyleClass().add("erreur-formulaire");
        erreur.setManaged(false);
        erreur.setVisible(false);

        Button annuler = new Button(Messages.t("commun.annuler"));
        annuler.getStyleClass().add("bouton-secondaire");
        annuler.setOnAction(e -> {
            vider();
            surAnnulation.run();
        });
        Button enregistrer = new Button(Messages.t("createur.enregistrerScenario"));
        enregistrer.getStyleClass().add("bouton-principal");
        enregistrer.setOnAction(e -> enregistrer());
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox boutons = new HBox(10, ligneProgrammation, espace, annuler, enregistrer);
        boutons.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(titre, champNom, sousTitre(Messages.t("createur.actions")), ligneAction, brouillon, erreur, boutons);
    }

    // Toute la maison, puis chaque pièce suivie de ses appareils pilotables.
    private static List<Cible> cibles(Maison maison) {
        List<Cible> liste = new ArrayList<>();
        liste.add(new Cible(maison, Messages.t("createur.toutelamaison")));
        for (Piece piece : maison.getPieces()) {
            if (!FabriqueActions.actionsPossibles(piece).isEmpty()) {
                liste.add(new Cible(piece, "▸  " + piece.getNom()));
            }
            for (Appareil appareil : piece.getAppareils()) {
                if (!FabriqueActions.actionsPossibles(appareil).isEmpty()) {
                    liste.add(new Cible(appareil, "        " + Icones.de(appareil.getType()) + "  " + appareil.getNom()));
                }
            }
        }
        return liste;
    }

    private static Label sousTitre(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("libelle-reglage");
        return label;
    }

    private void surChangementCible(Cible cible) {
        choixAction.getItems().setAll(cible == null ? List.of() : FabriqueActions.actionsPossibles(cible.element()));
        if (!choixAction.getItems().isEmpty()) {
            choixAction.getSelectionModel().selectFirst();
        }
    }

    // Le champ de valeur n'apparaît que pour les actions qui en demandent une.
    private void surChangementAction(ModeleAction modele) {
        boolean avecValeur = modele != null && modele.avecParametre();
        choixValeur.setVisible(avecValeur);
        choixValeur.setManaged(avecValeur);
        unite.setVisible(avecValeur);
        unite.setManaged(avecValeur);
        if (avecValeur) {
            Parametre p = modele.parametre();
            choixValeur.setValueFactory(new SpinnerValueFactory.DoubleSpinnerValueFactory(
                    p.min(), p.max(), p.defaut(), p.pas()));
            unite.setText(p.unite());
        }
    }

    private void ajouterAction() {
        ModeleAction modele = choixAction.getValue();
        if (modele == null) {
            return;
        }
        double valeur = modele.avecParametre() ? choixValeur.getValue() : 0;
        actions.add(modele.creer(valeur));
        masquerErreur();
        afficherBrouillon();
    }

    // Affiche les actions déjà ajoutées, chacune avec un bouton pour la retirer.
    private void afficherBrouillon() {
        brouillon.getChildren().clear();
        if (actions.isEmpty()) {
            Label vide = new Label(Messages.t("createur.aucuneAction"));
            vide.getStyleClass().add("texte-secondaire");
            brouillon.getChildren().add(vide);
            return;
        }
        for (int i = 0; i < actions.size(); i++) {
            Action action = actions.get(i);
            Label texte = new Label((i + 1) + ".  " + Libelles.action(action));
            texte.getStyleClass().add("ligne-action");
            Region espace = new Region();
            HBox.setHgrow(espace, Priority.ALWAYS);
            Button retirer = new Button("✕");
            retirer.getStyleClass().add("bouton-lien");
            retirer.setOnAction(e -> {
                actions.remove(action);
                afficherBrouillon();
            });
            HBox ligne = new HBox(8, texte, espace, retirer);
            ligne.setAlignment(Pos.CENTER_LEFT);
            ligne.getStyleClass().add("ligne-appareil");
            brouillon.getChildren().add(ligne);
        }
    }

    private void enregistrer() {
        try {
            if (actions.isEmpty()) {
                throw new IllegalArgumentException(Messages.t("createur.auMoinsUneAction"));
            }
            Scenario scenario = new Scenario(champNom.getText() == null ? "" : champNom.getText());
            actions.forEach(scenario::ajouter);
            if (programmer.isSelected()) {
                scenario.setProgrammation(new Programmation(
                        LocalTime.of(choixHeure.getValue(), choixMinute.getValue()), true));
            }
            surEnregistrement.accept(scenario);
            vider();
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    /**
     * Ouvre le formulaire prérempli avec un scénario existant, pour le modifier.
     *
     * @param scenario le scénario à modifier
     */
    public void editer(Scenario scenario) {
        vider();
        enModification = scenario;
        titre.setText(Messages.t("createur.modifierScenario", scenario.getNom()));
        champNom.setText(scenario.getNom());
        actions.addAll(scenario.getActions());
        scenario.getProgrammation().ifPresent(p -> programmerA(p.heure()));
        afficherBrouillon();
    }

    /**
     * Retourne le scénario en cours de modification.
     *
     * @return le scénario, ou {@code null} pour une création
     */
    public Scenario getEnModification() {
        return enModification;
    }

    /** Remet le formulaire à zéro. */
    public void vider() {
        enModification = null;
        titre.setText(Messages.t("createur.nouveauScenario"));
        champNom.clear();
        actions.clear();
        choixCible.getSelectionModel().clearSelection();
        programmer.setSelected(false);
        masquerErreur();
        afficherBrouillon();
    }

    private void afficherErreur(String message) {
        erreur.setText("⚠  " + message);
        erreur.setManaged(true);
        erreur.setVisible(true);
    }

    private void masquerErreur() {
        erreur.setManaged(false);
        erreur.setVisible(false);
    }

    // ----- Accès pour les tests : ils remplissent le formulaire comme un utilisateur -----

    /**
     * Retourne le champ du nom.
     *
     * @return le champ texte
     */
    public TextField getChampNom() {
        return champNom;
    }

    /**
     * Retourne la liste des cibles.
     *
     * @return la liste déroulante
     */
    public ComboBox<Cible> getChoixCible() {
        return choixCible;
    }

    /**
     * Retourne la liste des actions possibles pour la cible choisie.
     *
     * @return la liste déroulante
     */
    public ComboBox<ModeleAction> getChoixAction() {
        return choixAction;
    }

    /**
     * Retourne le champ de valeur (niveau, consigne).
     *
     * @return le champ numérique
     */
    public Spinner<Double> getChoixValeur() {
        return choixValeur;
    }

    /** Clique sur « Ajouter l'action ». */
    public void cliquerAjouterAction() {
        ajouterAction();
    }

    /**
     * Coche la programmation et choisit l'heure.
     *
     * @param heure l'heure de déclenchement (minutes multiples de 5)
     */
    public void programmerA(LocalTime heure) {
        programmer.setSelected(true);
        choixHeure.getValueFactory().setValue(heure.getHour());
        choixMinute.getValueFactory().setValue(heure.getMinute());
    }

    /** Clique sur « Enregistrer le scénario ». */
    public void cliquerEnregistrer() {
        enregistrer();
    }

    /**
     * Retourne le message d'erreur affiché.
     *
     * @return le message, ou une chaîne vide s'il n'y en a pas
     */
    public String getErreur() {
        return erreur.isVisible() ? erreur.getText() : "";
    }

    /**
     * Retourne le nombre d'actions déjà ajoutées au brouillon.
     *
     * @return le nombre d'actions
     */
    public int getNombreActions() {
        return actions.size();
    }
}
