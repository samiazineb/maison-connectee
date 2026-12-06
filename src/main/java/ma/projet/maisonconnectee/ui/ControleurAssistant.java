package ma.projet.maisonconnectee.ui;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.agent.Assistant;
import ma.projet.maisonconnectee.agent.EtapeAgent;
import ma.projet.maisonconnectee.agent.ReponseAgent;

/**
 * Contrôleur de l'écran « Assistant IA » : une discussion avec la maison (T9.4).
 *
 * <p>Chaque message de l'utilisateur s'affiche dans une bulle à droite ; la réponse de
 * l'assistant à gauche, avec la liste des actions faites (✓ réussie, ✗ impossible) et le moteur
 * qui a compris la phrase (Claude ou local).
 *
 * <p>La réponse est calculée sur un <b>fil d'exécution séparé</b> : un appel à Claude peut
 * prendre quelques secondes, et l'interface ne doit pas se figer pendant ce temps. Le résultat
 * est ensuite affiché sur le fil de JavaFX ({@link Platform#runLater(Runnable)}).
 */
public class ControleurAssistant implements EcranRafraichissable {

    private static final Logger log = LoggerFactory.getLogger(ControleurAssistant.class);

    private static final List<String> SUGGESTIONS = List.of(
            "Allume le salon",
            "Il fait sombre dans le bureau",
            "J'ai froid dans la chambre enfant",
            "Prépare la maison pour la nuit",
            "Qu'est-ce qui est allumé ?",
            "Combien j'ai consommé aujourd'hui ?");

    private final Assistant assistant;
    private final ExecutorService executeur = Executors.newSingleThreadExecutor(tache -> {
        Thread fil = new Thread(tache, "assistant-ia");
        fil.setDaemon(true); // ne bloque pas la fermeture de l'application
        return fil;
    });
    private final ReadOnlyBooleanWrapper occupe = new ReadOnlyBooleanWrapper(false);

    @FXML
    private ComboBox<Assistant.Mode> choixMode;
    @FXML
    private Label etatMoteur;
    @FXML
    private Button boutonNouvelle;
    @FXML
    private ScrollPane defilement;
    @FXML
    private VBox fil;
    @FXML
    private FlowPane suggestions;
    @FXML
    private TextField champ;
    @FXML
    private Button boutonEnvoyer;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurAssistant(ContexteApplication contexte) {
        this.assistant = contexte.getAssistant();
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        choixMode.getItems().setAll(Assistant.Mode.values());
        choixMode.setValue(assistant.getMode());
        choixMode.valueProperty().addListener((obs, ancien, mode) -> {
            assistant.setMode(mode);
            afficherEtatMoteur();
        });
        afficherEtatMoteur();

        for (String suggestion : SUGGESTIONS) {
            Button bouton = new Button(suggestion);
            bouton.getStyleClass().add("suggestion");
            bouton.setOnAction(e -> envoyer(suggestion));
            bouton.disableProperty().bind(occupe.getReadOnlyProperty());
            suggestions.getChildren().add(bouton);
        }
        champ.disableProperty().bind(occupe.getReadOnlyProperty());
        boutonEnvoyer.disableProperty().bind(occupe.getReadOnlyProperty().or(champ.textProperty().isEmpty()));
        // Le fil défile tout seul jusqu'au dernier message.
        fil.heightProperty().addListener((obs, ancienne, nouvelle) -> defilement.setVvalue(1.0));
        accueillir();
    }

    @Override
    public void rafraichir() {
        afficherEtatMoteur();
        Platform.runLater(champ::requestFocus);
    }

    /** Envoie le texte du champ de saisie (touche Entrée ou bouton « Envoyer »). */
    @FXML
    private void envoyer() {
        String texte = champ.getText();
        if (texte != null && !texte.isBlank()) {
            envoyer(texte.strip());
        }
    }

    /**
     * Envoie un message à l'assistant : la bulle de l'utilisateur s'affiche tout de suite, la
     * réponse dès qu'elle est prête.
     *
     * @param message la phrase de l'utilisateur
     */
    public void envoyer(String message) {
        if (occupe.get() || message.isBlank()) {
            return;
        }
        occupe.set(true);
        champ.clear();
        fil.getChildren().add(bulleUtilisateur(message));
        Node attente = bulleAttente();
        fil.getChildren().add(attente);
        executeur.submit(() -> {
            ReponseAgent reponse;
            try {
                reponse = assistant.repondre(message);
            } catch (RuntimeException e) {
                log.error("Erreur de l'assistant", e);
                reponse = new ReponseAgent("Désolé, une erreur est survenue : " + e.getMessage(), List.of(), "—", "");
            }
            ReponseAgent finale = reponse;
            Platform.runLater(() -> {
                fil.getChildren().remove(attente);
                fil.getChildren().add(bulleAssistant(finale));
                occupe.set(false);
                champ.requestFocus();
            });
        });
    }

    /** Efface la discussion et la mémoire de l'assistant. */
    @FXML
    private void nouvelleConversation() {
        assistant.oublier();
        fil.getChildren().clear();
        accueillir();
    }

    // ----- Bulles -----

    private void accueillir() {
        fil.getChildren().add(bulleAssistant(new ReponseAgent(
                "Bonjour ! Je pilote la maison pour vous. Demandez-moi d'allumer, d'éteindre, de régler la "
                        + "température, de lancer un scénario, ou dites simplement ce que vous ressentez "
                        + "(« il fait sombre », « j'ai froid »). Tapez « aide » pour tout voir.",
                List.of(), "", "")));
    }

    private Node bulleUtilisateur(String message) {
        Label texte = new Label(message);
        texte.setWrapText(true);
        texte.getStyleClass().add("bulle-utilisateur");
        texte.setMaxWidth(560);
        HBox ligne = new HBox(texte);
        ligne.setAlignment(Pos.CENTER_RIGHT);
        return ligne;
    }

    private Node bulleAttente() {
        Label points = new Label("L'assistant réfléchit…");
        points.getStyleClass().addAll("bulle-assistant", "bulle-attente");
        HBox ligne = new HBox(points);
        ligne.setAlignment(Pos.CENTER_LEFT);
        return ligne;
    }

    private Node bulleAssistant(ReponseAgent reponse) {
        VBox bulle = new VBox(8);
        bulle.getStyleClass().add("bulle-assistant");
        bulle.setMaxWidth(640);

        Label texte = new Label(reponse.texte());
        texte.setWrapText(true);
        texte.getStyleClass().add("texte-reponse");
        bulle.getChildren().add(texte);

        // Les actions faites, pour voir exactement ce que l'assistant a changé (T9.5).
        if (!reponse.etapes().isEmpty()) {
            VBox etapes = new VBox(4);
            etapes.getStyleClass().add("liste-etapes");
            for (EtapeAgent etape : reponse.etapes()) {
                etapes.getChildren().add(ligneEtape(etape, reponse.moteur()));
            }
            bulle.getChildren().add(etapes);
        }

        if (!reponse.moteur().isBlank() || !reponse.remarque().isBlank()) {
            HBox pied = new HBox(8);
            pied.setAlignment(Pos.CENTER_LEFT);
            if (!reponse.moteur().isBlank()) {
                Label moteur = new Label(reponse.moteur());
                moteur.getStyleClass().addAll("badge-moteur",
                        reponse.moteur().equals("Claude") ? "badge-claude" : "badge-local");
                pied.getChildren().add(moteur);
            }
            if (!reponse.remarque().isBlank()) {
                Label remarque = new Label(reponse.remarque());
                remarque.setWrapText(true);
                remarque.getStyleClass().add("remarque-moteur");
                pied.getChildren().add(remarque);
            }
            bulle.getChildren().add(pied);
        }
        HBox ligne = new HBox(bulle);
        ligne.setAlignment(Pos.CENTER_LEFT);
        return ligne;
    }

    private Node ligneEtape(EtapeAgent etape, String moteur) {
        boolean reussie = etape.resultat().succes();
        Label icone = new Label(!reussie ? "✗" : etape.resultat().action() ? "✓" : "i");
        icone.getStyleClass().addAll("icone-etape",
                !reussie ? "etape-echec" : etape.resultat().action() ? "etape-action" : "etape-info");
        icone.setMinWidth(Region.USE_PREF_SIZE);
        Label appel = new Label(etape.decrireAppel());
        appel.getStyleClass().add("appel-etape");
        appel.setTooltip(new Tooltip(etape.resultat().message()));
        VBox textes = new VBox(2, appel);
        // Claude reformule : on montre aussi le compte rendu exact de chaque outil.
        if (moteur.equals("Claude") || !reussie) {
            Label detail = new Label(etape.resultat().message());
            detail.setWrapText(true);
            detail.getStyleClass().add("detail-etape");
            textes.getChildren().add(detail);
        }
        HBox.setHgrow(textes, Priority.ALWAYS);
        HBox ligne = new HBox(8, icone, textes);
        ligne.setAlignment(Pos.TOP_LEFT);
        return ligne;
    }

    private void afficherEtatMoteur() {
        Assistant.Mode mode = assistant.getMode();
        boolean cle = assistant.claudeConfigure();
        String texte;
        boolean enLigne;
        switch (mode) {
            case LOCAL -> {
                texte = "Hors ligne : compréhension par mots-clés";
                enLigne = false;
            }
            case CLAUDE -> {
                texte = cle ? "Claude" : "Aucune clé ANTHROPIC_API_KEY : Claude indisponible";
                enLigne = cle;
            }
            default -> {
                texte = cle ? "Claude, avec repli local" : "Pas de clé ANTHROPIC_API_KEY : assistant local";
                enLigne = cle;
            }
        }
        etatMoteur.setText(texte);
        etatMoteur.getStyleClass().removeAll("en-ligne", "hors-ligne");
        etatMoteur.getStyleClass().add(enLigne ? "en-ligne" : "hors-ligne");
    }

    // ----- Accès pour les tests -----

    /**
     * Indique si une réponse est en cours de calcul.
     *
     * @return la propriété « occupé »
     */
    public ReadOnlyBooleanProperty occupeProperty() {
        return occupe.getReadOnlyProperty();
    }

    /** @return le fil de la discussion */
    public VBox getFil() {
        return fil;
    }

    /** @return le champ de saisie */
    public TextField getChamp() {
        return champ;
    }

    /** @return le choix du moteur */
    public ComboBox<Assistant.Mode> getChoixMode() {
        return choixMode;
    }

    /** @return l'étiquette d'état du moteur */
    public Label getEtatMoteur() {
        return etatMoteur;
    }

    /** @return la barre de suggestions */
    public FlowPane getSuggestions() {
        return suggestions;
    }

    /** @return le bouton « Nouvelle conversation » */
    public Button getBoutonNouvelle() {
        return boutonNouvelle;
    }
}
