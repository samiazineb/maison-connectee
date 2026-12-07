package ma.projet.maisonconnectee.ui.composant;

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
import ma.projet.maisonconnectee.ia.habitude.SuggestionRegle;
import ma.projet.maisonconnectee.regle.Regle;

/**
 * Une règle suggérée par l'IA d'après les habitudes observées (T8.5), dans l'écran « Analyses IA » :
 * ce qu'elle propose, pourquoi (ce qui a été observé), la règle elle-même (SI ... ALORS ...) et
 * deux boutons, « Créer la règle » et « Ignorer ».
 *
 * <p>Comme {@link CarteConseil}, la carte prévient le contrôleur par des fonctions de rappel et se
 * met à jour sans être recréée.
 */
public class CarteSuggestion extends VBox {

    private final Label titre = new Label();
    private final Label justification = new Label();
    private final Label condition = new Label();
    private final Label action = new Label();
    private final Label nomRegle = new Label();
    private final Button boutonCreer = new Button(Messages.t("suggestion.creer"));
    private final Button boutonIgnorer = new Button(Messages.t("suggestion.ignorer"));
    private SuggestionRegle suggestion;

    /**
     * Crée une carte vide ; {@link #afficher} lui donne son contenu.
     *
     * @param creer   appelé quand on clique sur « Créer la règle »
     * @param ignorer appelé quand on clique sur « Ignorer »
     */
    public CarteSuggestion(Consumer<SuggestionRegle> creer, Consumer<SuggestionRegle> ignorer) {
        getStyleClass().add("carte-suggestion");

        Label pastille = new Label("⚙");
        pastille.getStyleClass().addAll("pastille-conseil", "pastille-violet");
        pastille.setMinWidth(Region.USE_PREF_SIZE);
        titre.getStyleClass().add("titre-conseil");
        titre.setWrapText(true);
        justification.getStyleClass().add("detail-conseil");
        justification.setWrapText(true);
        VBox textes = new VBox(3, titre, justification);
        textes.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(textes, Priority.ALWAYS);
        HBox entete = new HBox(14, pastille, textes);
        entete.setAlignment(Pos.TOP_LEFT);

        // La règle proposée, présentée comme dans l'écran « Règles »
        VBox regle = new VBox(6, ligne(Messages.t("regle.si"), "mot-cle-si", condition),
                ligne(Messages.t("regle.alors"), "mot-cle-alors", action));
        regle.getStyleClass().add("corps-suggestion");

        nomRegle.getStyleClass().add("texte-secondaire");
        nomRegle.setWrapText(true);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        boutonCreer.getStyleClass().add("bouton-principal");
        boutonCreer.setMinWidth(Region.USE_PREF_SIZE);
        boutonCreer.setOnAction(e -> creer.accept(suggestion));
        boutonIgnorer.getStyleClass().add("bouton-lien");
        boutonIgnorer.setMinWidth(Region.USE_PREF_SIZE);
        boutonIgnorer.setOnAction(e -> ignorer.accept(suggestion));
        HBox pied = new HBox(10, nomRegle, espace, boutonIgnorer, boutonCreer);
        pied.setAlignment(Pos.CENTER_LEFT);
        pied.getStyleClass().add("pied-suggestion");

        getChildren().addAll(entete, regle, pied);
    }

    // Une ligne « SI condition » ou « ALORS action », avec le mot-clé en pastille colorée.
    private static HBox ligne(String motCle, String style, Label texte) {
        Label cle = new Label(motCle);
        cle.getStyleClass().addAll("mot-cle", style);
        cle.setMinWidth(Region.USE_PREF_SIZE);
        texte.getStyleClass().add("ligne-action");
        texte.setWrapText(true);
        texte.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(texte, Priority.ALWAYS);
        HBox ligne = new HBox(10, cle, texte);
        ligne.setAlignment(Pos.TOP_LEFT);
        return ligne;
    }

    /**
     * Affiche une suggestion (ou sa nouvelle version : la justification évolue avec les jours).
     *
     * @param suggestion la suggestion
     */
    public void afficher(SuggestionRegle suggestion) {
        this.suggestion = suggestion;
        Regle regle = suggestion.regle();
        titre.setText(suggestion.titre());
        justification.setText(suggestion.justification());
        condition.setText(Libelles.condition(regle.getCondition()));
        action.setText(Libelles.action(regle.getAction()));
        nomRegle.setText(Messages.t("suggestion.nom", Libelles.cite(regle.getNom()),
                Libelles.priorite(regle.getPriorite()).toLowerCase(Messages.locale())));
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne la suggestion affichée.
     *
     * @return la suggestion
     */
    public SuggestionRegle getSuggestion() {
        return suggestion;
    }

    /**
     * Retourne le bouton « Créer la règle ».
     *
     * @return le bouton
     */
    public Button getBoutonCreer() {
        return boutonCreer;
    }

    /**
     * Retourne le bouton « Ignorer ».
     *
     * @return le bouton
     */
    public Button getBoutonIgnorer() {
        return boutonIgnorer;
    }
}
