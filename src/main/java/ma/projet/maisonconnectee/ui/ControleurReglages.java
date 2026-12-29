package ma.projet.maisonconnectee.ui;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.i18n.Langue;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.securite.Permission;
import ma.projet.maisonconnectee.ui.composant.Interrupteur;

/**
 * Contrôleur de l'écran « Réglages » (T3.5, complété en T11.1 et T11.2).
 *
 * <p>Il propose :
 * <ul>
 *   <li>la bascule entre thème clair et sombre (même effet que le bouton de la barre du haut :
 *       les deux observent le même {@link GestionnaireTheme}) ;</li>
 *   <li>le choix de la langue : il suffit de changer la langue du {@link GestionnaireLangue} ;
 *       la fenêtre, qui l'observe, reconstruit alors tous les écrans dans la nouvelle langue ;</li>
 *   <li>la carte « Sauvegarde » : où est le fichier, quand a eu lieu la dernière sauvegarde,
 *       sauvegarder tout de suite ou repartir de la maison de démonstration ;</li>
 *   <li>le rappel des réglages lus dans {@code application.properties} (T0.4).</li>
 * </ul>
 */
public class ControleurReglages {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ContexteApplication contexte;
    // Version « booléenne » du thème, pour pouvoir la lier à un interrupteur.
    private final BooleanProperty themeSombre = new SimpleBooleanProperty(this, "themeSombre");
    // Écouteurs gardés en champs et branchés « faiblement » : quand l'écran est reconstruit
    // (changement de langue), l'ancien contrôleur peut être libéré par le ramasse-miettes.
    private final ChangeListener<Theme> surTheme = (obs, ancien, nouveau) -> themeSombre.set(nouveau == Theme.SOMBRE);
    private final ChangeListener<LocalDateTime> surSauvegarde = (obs, ancienne, nouvelle) -> afficherDerniere(nouvelle);

    @FXML
    private HBox ligneTheme;
    @FXML
    private ComboBox<Langue> choixLangue;
    @FXML
    private Label aideSauvegarde;
    @FXML
    private Label fichierSauvegarde;
    @FXML
    private Label derniereSauvegarde;
    @FXML
    private Label messageSauvegarde;
    @FXML
    private Button boutonSauvegarder;
    @FXML
    private Button boutonRecommencer;
    @FXML
    private Label prixKwh;
    @FXML
    private Label vitesse;
    @FXML
    private Label langue;

    // Confirmation affichée dans la carte (pas de fenêtre modale) avant d'effacer la sauvegarde.
    private final FlowPane confirmation = new FlowPane();
    private final Button boutonConfirmer = new Button(Messages.t("reglages.confirmation.oui"));
    private final Button boutonAnnuler = new Button(Messages.t("reglages.confirmation.non"));

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurReglages(ContexteApplication contexte) {
        this.contexte = contexte;
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        initialiserTheme();
        initialiserLangue();
        initialiserSauvegarde();

        prixKwh.setText(String.format(Locale.ROOT, "%.2f MAD", Configuration.prixKwh()));
        vitesse.setText("×" + Configuration.vitesseSimulation());
        langue.setText(Langue.depuis(Configuration.langue()).getNomNatif());
    }

    private void initialiserTheme() {
        GestionnaireTheme gestionnaire = contexte.getTheme();
        // Thème -> interrupteur
        themeSombre.set(gestionnaire.getTheme() == Theme.SOMBRE);
        gestionnaire.themeProperty().addListener(new WeakChangeListener<>(surTheme));
        // Interrupteur -> thème
        themeSombre.addListener((obs, ancien, sombre) -> gestionnaire.setTheme(sombre ? Theme.SOMBRE : Theme.CLAIR));

        Interrupteur interrupteur = new Interrupteur();
        interrupteur.selectionneProperty().bindBidirectional(themeSombre);
        ligneTheme.getChildren().add(interrupteur);
    }

    private void initialiserLangue() {
        // Chaque langue est affichée dans sa propre écriture : « English », « العربية »…
        choixLangue.setConverter(Libelles.convertisseur(Langue::getNomNatif));
        choixLangue.getItems().setAll(Langue.values());
        choixLangue.setValue(contexte.getLangue().getLangue());
        choixLangue.valueProperty().addListener((obs, ancienne, nouvelle) -> {
            if (nouvelle != null) {
                contexte.getLangue().setLangue(nouvelle);
            }
        });
    }

    private void initialiserSauvegarde() {
        aideSauvegarde.setText(Messages.t("reglages.sauvegardeAide", Configuration.intervalleSauvegarde()));
        confirmation.getStyleClass().add("confirmation-reglages");
        boutonConfirmer.getStyleClass().add("bouton-danger");
        boutonAnnuler.getStyleClass().add("bouton-secondaire");
        Label question = new Label(Messages.t("reglages.confirmation.texte"));
        question.setWrapText(true);
        question.getStyleClass().add("message-alerte");
        confirmation.getChildren().setAll(question, boutonConfirmer, boutonAnnuler);
        boutonConfirmer.setOnAction(e -> confirmerRecommencement());
        boutonAnnuler.setOnAction(e -> montrerConfirmation(false));
        montrerConfirmation(false);
        if (boutonRecommencer.getParent() instanceof FlowPane actions
                && actions.getParent() instanceof javafx.scene.layout.Pane carte) {
            carte.getChildren().add(confirmation);
        }

        Optional<ServiceSauvegarde> service = contexte.getSauvegarde();
        if (service.isEmpty()) {
            fichierSauvegarde.setText("—");
            derniereSauvegarde.setText("—");
            messageSauvegarde.setText(Messages.t("reglages.sauvegardeAbsente"));
            boutonSauvegarder.setDisable(true);
            boutonRecommencer.setDisable(true);
            return;
        }
        fichierSauvegarde.setText(service.get().emplacement());
        // Contrôle d'accès : seul l'administrateur peut effacer la sauvegarde.
        boutonRecommencer.setVisible(contexte.peut(Permission.REINITIALISER));
        boutonRecommencer.setManaged(contexte.peut(Permission.REINITIALISER));
        service.get().derniereSauvegardeProperty().addListener(new WeakChangeListener<>(surSauvegarde));
        afficherDerniere(service.get().derniereSauvegardeProperty().get());
    }

    private void afficherDerniere(LocalDateTime instant) {
        derniereSauvegarde.setText(instant == null ? Messages.t("reglages.jamais") : instant.format(HEURE));
    }

    /** Sauvegarde tout de suite et affiche le résultat. */
    @FXML
    private void sauvegarder() {
        contexte.getSauvegarde().ifPresent(service -> {
            String erreur = service.sauvegarderSansErreur();
            messageSauvegarde.getStyleClass().removeAll("message-succes", "message-alerte");
            if (erreur == null) {
                messageSauvegarde.setText(Messages.t("reglages.sauvegardeOk", LocalDateTime.now().format(HEURE)));
                messageSauvegarde.getStyleClass().add("message-succes");
            } else {
                messageSauvegarde.setText(Messages.t("reglages.sauvegardeErreur", erreur));
                messageSauvegarde.getStyleClass().add("message-alerte");
            }
        });
    }

    /** Premier clic sur « Recommencer » : demande confirmation. */
    @FXML
    private void recommencer() {
        montrerConfirmation(true);
    }

    private void confirmerRecommencement() {
        montrerConfirmation(false);
        contexte.verifier(Permission.REINITIALISER);
        // Efface la sauvegarde ; la fenêtre remplace ensuite toute la maison par la démonstration.
        contexte.getSauvegarde().ifPresent(ServiceSauvegarde::recommencer);
    }

    private void montrerConfirmation(boolean visible) {
        confirmation.setVisible(visible);
        confirmation.setManaged(visible);
        boutonRecommencer.setDisable(visible);
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne la liste de choix de la langue.
     *
     * @return la liste déroulante
     */
    ComboBox<Langue> getChoixLangue() {
        return choixLangue;
    }
}
