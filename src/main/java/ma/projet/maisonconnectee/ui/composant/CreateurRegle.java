package ma.projet.maisonconnectee.ui.composant;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.domain.action.FabriqueActions;
import ma.projet.maisonconnectee.domain.action.FabriqueActions.ModeleAction;
import ma.projet.maisonconnectee.domain.action.FabriqueActions.Parametre;
import ma.projet.maisonconnectee.domain.capteur.Capteur;
import ma.projet.maisonconnectee.domain.capteur.CapteurBinaire;
import ma.projet.maisonconnectee.domain.capteur.CapteurNumerique;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.condition.Comparateur;
import ma.projet.maisonconnectee.regle.condition.Condition;
import ma.projet.maisonconnectee.regle.condition.ConditionDetection;
import ma.projet.maisonconnectee.regle.condition.ConditionEt;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionHeure;
import ma.projet.maisonconnectee.regle.condition.ConditionOu;
import ma.projet.maisonconnectee.regle.condition.ConditionSeuil;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.Scenario;

/**
 * Formulaire de création d'une règle « SI ... ALORS ... » (T6.4).
 *
 * <p>On donne un nom à la règle, puis :
 * <ol>
 *   <li><b>SI</b> : on ajoute une ou plusieurs conditions. Pour chacune, on choisit sa sorte
 *       (détection, mesure d'un capteur, plage horaire, état d'un appareil), on la règle, et on peut
 *       exiger qu'elle dure (« depuis au moins 10 min »). Avec plusieurs conditions, on choisit si
 *       elles doivent être <i>toutes</i> vraies (ET) ou si <i>une seule</i> suffit (OU).</li>
 *   <li><b>ALORS</b> : on choisit une cible (la maison, une pièce, un appareil ou un scénario) puis
 *       une action, comme dans le créateur de scénarios de la phase 5.</li>
 *   <li>Enfin, sa priorité et son délai d'anti-rebond (T6.5).</li>
 * </ol>
 * Un aperçu affiche la règle en français pendant qu'on la construit.
 *
 * <p>Chaque sorte de condition a son propre petit éditeur ({@code EditeurCondition}) : pour en
 * proposer une nouvelle, il suffit d'écrire un nouvel éditeur, sans toucher au reste du formulaire
 * (pattern Strategy, comme les conditions elles-mêmes).
 */
public class CreateurRegle extends VBox {

    /**
     * Une cible proposée pour la partie ALORS : la maison, une pièce, un appareil, ou un scénario
     * (un scénario est lui-même une action, pattern Command).
     *
     * @param libelle  le texte affiché
     * @param element  la maison, la pièce ou l'appareil ; {@code null} pour un scénario
     * @param scenario le scénario à lancer ; {@code null} pour un élément de la maison
     */
    public record Cible(String libelle, ElementMaison element, Scenario scenario) {

        /**
         * Liste les actions possibles sur cette cible.
         *
         * @return les actions de la {@link FabriqueActions}, ou « Lancer le scénario »
         */
        public List<ModeleAction> actions() {
            if (scenario != null) {
                return List.of(new ModeleAction("Lancer le scénario", null, valeur -> scenario));
            }
            return FabriqueActions.actionsPossibles(element);
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    private final Maison maison;
    private final GestionnaireScenarios scenarios;
    private final Consumer<Regle> surEnregistrement;

    private final TextField champNom = new TextField();
    // SI
    private final EditeurDetection editeurDetection;
    private final EditeurMesure editeurMesure;
    private final EditeurHeure editeurHeure = new EditeurHeure();
    private final EditeurEtat editeurEtat;
    private final ComboBox<EditeurCondition> choixType = new ComboBox<>();
    private final HBox zoneChamps = new HBox();
    private final CheckBox depuis = new CheckBox(Messages.t("createur.depuis"));
    private final Spinner<Integer> minutesDepuis = new Spinner<>(1, 240, 10);
    private final VBox brouillon = new VBox(6);
    private final List<Condition> conditions = new ArrayList<>();
    private final RadioButton lienEt = new RadioButton(Messages.t("createur.lienEt"));
    private final RadioButton lienOu = new RadioButton(Messages.t("createur.lienOu"));
    private final HBox ligneLien;
    // ALORS
    private final ComboBox<Cible> choixCible = new ComboBox<>();
    private final ComboBox<ModeleAction> choixAction = new ComboBox<>();
    private final Spinner<Double> choixValeur = new Spinner<>();
    private final Label unite = new Label();
    // Réglages
    private final ComboBox<Priorite> choixPriorite = new ComboBox<>();
    private final Spinner<Integer> choixAntiRebond = new Spinner<>(0, 120, 5);
    private final Label apercu = new Label();
    private final Label erreur = new Label();

    /**
     * Crée le formulaire.
     *
     * @param maison            la maison dont on propose les capteurs, pièces et appareils
     * @param scenarios         les scénarios qu'une règle peut lancer
     * @param surEnregistrement reçoit la règle créée ; s'il lève une
     *                          {@link IllegalArgumentException} (nom déjà pris...), son message est
     *                          affiché et le formulaire reste ouvert
     * @param surAnnulation     appelé quand on clique sur « Annuler »
     */
    public CreateurRegle(Maison maison, GestionnaireScenarios scenarios, Consumer<Regle> surEnregistrement,
                         Runnable surAnnulation) {
        this.maison = maison;
        this.scenarios = scenarios;
        this.surEnregistrement = surEnregistrement;
        getStyleClass().addAll("carte", "createur-regle");

        Label titre = new Label(Messages.t("createur.nouvelleRegle"));
        titre.getStyleClass().add("titre-carte");
        champNom.setPromptText(Messages.t("createur.nomRegle"));

        // ----- SI : une sorte de condition, ses réglages, puis « Ajouter » -----
        editeurDetection = new EditeurDetection(maison.getAppareils(CapteurBinaire.class));
        editeurMesure = new EditeurMesure(maison.getAppareils(CapteurNumerique.class));
        editeurEtat = new EditeurEtat(maison.getAppareils().stream().filter(a -> !(a instanceof Capteur<?>)).toList());
        choixType.getItems().setAll(editeurDetection, editeurMesure, editeurHeure, editeurEtat);
        choixType.setPrefWidth(250);
        choixType.valueProperty().addListener((obs, ancien, editeur) -> {
            if (editeur != null) {
                zoneChamps.getChildren().setAll(editeur.champs);
            }
        });
        choixType.setValue(editeurDetection);
        HBox ligneType = new HBox(10, choixType, zoneChamps);
        ligneType.setAlignment(Pos.CENTER_LEFT);

        minutesDepuis.setPrefWidth(80);
        minutesDepuis.setEditable(true);
        minutesDepuis.disableProperty().bind(depuis.selectedProperty().not());
        depuis.setTooltip(new Tooltip(Messages.t("createur.depuis.aide")));
        Button ajouterCondition = new Button(Messages.t("createur.ajouterCondition"));
        ajouterCondition.getStyleClass().add("bouton-secondaire");
        ajouterCondition.setMinWidth(Region.USE_PREF_SIZE);
        ajouterCondition.setOnAction(e -> ajouterCondition());
        Region espaceDepuis = new Region();
        HBox.setHgrow(espaceDepuis, Priority.ALWAYS);
        HBox ligneDepuis = new HBox(8, depuis, minutesDepuis, new Label(Messages.t("createur.min")),
                espaceDepuis, ajouterCondition);
        ligneDepuis.setAlignment(Pos.CENTER_LEFT);

        brouillon.getStyleClass().add("liste-actions");
        ToggleGroup groupeLien = new ToggleGroup();
        lienEt.setToggleGroup(groupeLien);
        lienOu.setToggleGroup(groupeLien);
        lienEt.setSelected(true);
        groupeLien.selectedToggleProperty().addListener((obs, ancien, choix) -> mettreAJourApercu());
        Label agitQuand = new Label(Messages.t("createur.agitQuand"));
        agitQuand.getStyleClass().add("texte-secondaire");
        ligneLien = new HBox(14, agitQuand, lienEt, lienOu);
        ligneLien.setAlignment(Pos.CENTER_LEFT);

        // ----- ALORS : une cible, puis une action (et sa valeur éventuelle) -----
        choixCible.setPromptText(Messages.t("createur.cible"));
        choixCible.setVisibleRowCount(14);
        choixCible.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(choixCible, Priority.ALWAYS);
        // Dans la liste, les appareils sont décalés sous leur pièce ; une fois choisis, on affiche
        // leur nom sans ce décalage.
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
        choixValeur.valueProperty().addListener((obs, ancienne, valeur) -> mettreAJourApercu());
        surChangementAction(null);
        HBox ligneAction = new HBox(10, choixCible, choixAction, choixValeur, unite);
        ligneAction.setAlignment(Pos.CENTER_LEFT);

        // ----- Priorité et anti-rebond (T6.5) -----
        choixPriorite.getItems().setAll(Priorite.values());
        choixPriorite.setValue(Priorite.NORMALE);
        choixPriorite.setConverter(Libelles.convertisseur(Libelles::priorite));
        choixPriorite.setTooltip(new Tooltip(Messages.t("createur.priorite.aide")));
        choixAntiRebond.setPrefWidth(80);
        choixAntiRebond.setEditable(true);
        choixAntiRebond.setTooltip(new Tooltip(Messages.t("createur.antiRebond.aide")));
        Label libellePriorite = new Label(Messages.t("createur.priorite"));
        Label libelleAntiRebond = new Label(Messages.t("createur.antiRebond"));
        HBox.setMargin(libelleAntiRebond, new Insets(0, 0, 0, 18));
        HBox ligneReglages = new HBox(10, libellePriorite, choixPriorite, libelleAntiRebond, choixAntiRebond,
                new Label(Messages.t("createur.min")));
        ligneReglages.setAlignment(Pos.CENTER_LEFT);

        apercu.getStyleClass().add("apercu-regle");
        apercu.setWrapText(true);
        apercu.setMaxWidth(Double.MAX_VALUE);
        erreur.getStyleClass().add("erreur-formulaire");
        erreur.setWrapText(true);
        masquerErreur();

        Button annuler = new Button(Messages.t("commun.annuler"));
        annuler.getStyleClass().add("bouton-secondaire");
        annuler.setOnAction(e -> {
            vider();
            surAnnulation.run();
        });
        Button enregistrer = new Button(Messages.t("createur.enregistrerRegle"));
        enregistrer.getStyleClass().add("bouton-principal");
        enregistrer.setOnAction(e -> enregistrer());
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox boutons = new HBox(10, espace, annuler, enregistrer);
        boutons.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(titre, champNom,
                entete(Messages.t("regle.si"), "mot-cle-si", Messages.t("createur.si.aide")),
                ligneType, ligneDepuis, brouillon, ligneLien,
                entete(Messages.t("regle.alors"), "mot-cle-alors", Messages.t("createur.alors.aide")),
                ligneAction,
                entete(Messages.t("createur.reglages"), "mot-cle-reglages", Messages.t("createur.reglages.aide")),
                ligneReglages, apercu, erreur, boutons);
        rafraichirCibles();
        afficherBrouillon();
    }

    // Titre de section : le mot-clé en pastille colorée, suivi d'une phrase d'aide.
    private static HBox entete(String motCle, String style, String aide) {
        Label cle = new Label(motCle);
        cle.getStyleClass().addAll("mot-cle", style);
        Label texte = new Label(aide);
        texte.getStyleClass().add("texte-secondaire");
        HBox entete = new HBox(10, cle, texte);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.getStyleClass().add("entete-section");
        return entete;
    }

    /**
     * Recharge la liste des cibles de la partie ALORS : toute la maison, chaque pièce suivie de ses
     * appareils pilotables, puis les scénarios (un scénario créé entre-temps y apparaît).
     */
    public void rafraichirCibles() {
        Cible avant = choixCible.getValue();
        List<Cible> liste = new ArrayList<>();
        liste.add(new Cible(Messages.t("createur.toutelamaison"), maison, null));
        for (Piece piece : maison.getPieces()) {
            if (!FabriqueActions.actionsPossibles(piece).isEmpty()) {
                liste.add(new Cible("▸  " + piece.getNom(), piece, null));
            }
            for (Appareil appareil : piece.getAppareils()) {
                if (!FabriqueActions.actionsPossibles(appareil).isEmpty()) {
                    liste.add(new Cible("        " + Icones.de(appareil.getType()) + "  " + appareil.getNom(),
                            appareil, null));
                }
            }
        }
        for (Scenario scenario : scenarios.getScenarios()) {
            liste.add(new Cible("▶  " + Messages.t("createur.scenario", Libelles.cite(scenario.getNom())), null, scenario));
        }
        choixCible.getItems().setAll(liste);
        if (avant != null && liste.contains(avant)) {
            choixCible.setValue(avant);
        }
    }

    private void surChangementCible(Cible cible) {
        choixAction.getItems().setAll(cible == null ? List.of() : cible.actions());
        if (!choixAction.getItems().isEmpty()) {
            choixAction.getSelectionModel().selectFirst();
        }
        mettreAJourApercu();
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
        mettreAJourApercu();
    }

    // Ajoute au brouillon la condition réglée dans l'éditeur.
    private void ajouterCondition() {
        try {
            Condition condition = choixType.getValue().creer();
            if (depuis.isSelected()) {
                condition = condition.depuis(Duration.ofMinutes(minutesDepuis.getValue()));
            }
            conditions.add(condition);
            depuis.setSelected(false);
            masquerErreur();
            afficherBrouillon();
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    // Affiche les conditions déjà ajoutées, chacune avec un bouton pour la retirer.
    private void afficherBrouillon() {
        brouillon.getChildren().clear();
        if (conditions.isEmpty()) {
            Label vide = new Label(Messages.t("createur.aucuneCondition"));
            vide.getStyleClass().add("texte-secondaire");
            vide.setWrapText(true);
            brouillon.getChildren().add(vide);
        }
        for (int i = 0; i < conditions.size(); i++) {
            Condition condition = conditions.get(i);
            Label texte = new Label((i + 1) + ".  " + Libelles.condition(condition));
            texte.getStyleClass().add("ligne-action");
            texte.setWrapText(true);
            Region espace = new Region();
            HBox.setHgrow(espace, Priority.ALWAYS);
            Button retirer = new Button("✕");
            retirer.getStyleClass().add("bouton-lien");
            retirer.setOnAction(e -> {
                conditions.remove(condition);
                afficherBrouillon();
            });
            HBox ligne = new HBox(8, texte, espace, retirer);
            ligne.setAlignment(Pos.CENTER_LEFT);
            ligne.getStyleClass().add("ligne-appareil");
            brouillon.getChildren().add(ligne);
        }
        // ET / OU n'a de sens qu'à partir de deux conditions.
        ligneLien.setVisible(conditions.size() >= 2);
        ligneLien.setManaged(conditions.size() >= 2);
        mettreAJourApercu();
    }

    // Les conditions du brouillon, réunies par ET ou par OU ; null s'il n'y en a pas.
    private Condition conditionComplete() {
        if (conditions.isEmpty()) {
            return null;
        }
        if (conditions.size() == 1) {
            return conditions.get(0);
        }
        return lienOu.isSelected() ? new ConditionOu(conditions) : new ConditionEt(conditions);
    }

    // L'action choisie dans la partie ALORS ; null si aucune.
    private Action actionChoisie() {
        ModeleAction modele = choixAction.getValue();
        if (modele == null) {
            return null;
        }
        return modele.creer(modele.avecParametre() ? choixValeur.getValue() : 0);
    }

    private void mettreAJourApercu() {
        Condition condition = conditionComplete();
        String alors;
        try {
            Action action = actionChoisie();
            alors = action == null ? "…" : Libelles.action(action);
        } catch (IllegalArgumentException e) {
            alors = "…";
        }
        apercu.setText(Messages.t("createur.apercu") + "  " + Messages.t("regle.si") + " "
                + (condition == null ? "…" : Libelles.condition(condition)) + "  " + Messages.t("regle.alors") + " " + alors);
    }

    /**
     * Crée la règle et la transmet. Si aucune condition n'a été ajoutée au brouillon, la condition
     * réglée dans l'éditeur est prise automatiquement : on n'oblige pas à cliquer sur « Ajouter »
     * pour une règle à une seule condition.
     */
    private void enregistrer() {
        try {
            String nom = champNom.getText() == null ? "" : champNom.getText();
            if (nom.isBlank()) {
                throw new IllegalArgumentException(Messages.t("createur.donnezNom"));
            }
            if (conditions.isEmpty()) {
                ajouterCondition();
                if (conditions.isEmpty()) {
                    return; // l'erreur de la condition est déjà affichée
                }
            }
            Action action = actionChoisie();
            if (action == null) {
                throw new IllegalArgumentException(Messages.t("createur.choisissezAction"));
            }
            Regle regle = new Regle(nom, conditionComplete(), action, choixPriorite.getValue(),
                    Duration.ofMinutes(choixAntiRebond.getValue()));
            surEnregistrement.accept(regle);
            vider();
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    /** Remet le formulaire à zéro. */
    public void vider() {
        champNom.clear();
        conditions.clear();
        depuis.setSelected(false);
        lienEt.setSelected(true);
        choixCible.getSelectionModel().clearSelection();
        choixPriorite.setValue(Priorite.NORMALE);
        choixAntiRebond.getValueFactory().setValue(5);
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

    // Affiche un appareil avec son icône : « 💡  Lampe du couloir ».
    private static <A extends Appareil> StringConverter<A> convertisseur() {
        return new StringConverter<>() {
            @Override
            public String toString(A appareil) {
                return appareil == null ? "" : Icones.de(appareil.getType()) + "  " + appareil.getNom();
            }

            @Override
            public A fromString(String texte) {
                return null; // listes non éditables : jamais appelé
            }
        };
    }

    private static Spinner<Integer> spinnerHeure(int depart) {
        return deuxChiffres(new Spinner<>(0, 23, depart));
    }

    private static Spinner<Integer> spinnerMinute() {
        return deuxChiffres(new Spinner<>(0, 55, 0, 5));
    }

    // Affiche 07 et 00 plutôt que 7 et 0, comme une vraie heure.
    private static Spinner<Integer> deuxChiffres(Spinner<Integer> spinner) {
        spinner.setPrefWidth(72);
        spinner.getValueFactory().setConverter(new StringConverter<>() {
            @Override
            public String toString(Integer valeur) {
                return valeur == null ? "" : String.format("%02d", valeur);
            }

            @Override
            public Integer fromString(String texte) {
                try {
                    return Integer.valueOf(texte.strip());
                } catch (NumberFormatException e) {
                    return spinner.getValue();
                }
            }
        });
        return spinner;
    }

    // ----- Les éditeurs de condition : un par sorte de condition (Strategy) -----

    /** Une sorte de condition : ses champs de réglage, et de quoi créer la condition. */
    private abstract static class EditeurCondition {

        private final String libelle;
        final HBox champs = new HBox(8);

        EditeurCondition(String libelle) {
            this.libelle = libelle;
            champs.setAlignment(Pos.CENTER_LEFT);
        }

        /** Crée la condition réglée ; lève une IllegalArgumentException si un réglage manque. */
        abstract Condition creer();

        @Override
        public String toString() {
            return libelle;
        }
    }

    /** « Mouvement couloir : mouvement détecté », « Fenêtre : ouvert », « fumée détectée »... */
    private static final class EditeurDetection extends EditeurCondition {

        final ComboBox<CapteurBinaire> capteur = new ComboBox<>();
        final ComboBox<Boolean> attendu = new ComboBox<>();

        EditeurDetection(List<CapteurBinaire> capteurs) {
            super(Messages.t("createur.cond.detection"));
            capteur.getItems().setAll(capteurs);
            capteur.setConverter(convertisseur());
            capteur.setPrefWidth(240);
            attendu.getItems().setAll(true, false);
            // Les mots dépendent du capteur : « mouvement détecté » ou « ouvert »...
            attendu.setConverter(new StringConverter<>() {
                @Override
                public String toString(Boolean detection) {
                    return detection == null || capteur.getValue() == null ? ""
                            : Libelles.detection(capteur.getValue(), detection);
                }

                @Override
                public Boolean fromString(String texte) {
                    return null;
                }
            });
            attendu.setPrefWidth(170);
            capteur.valueProperty().addListener((obs, ancien, nouveau) -> {
                Boolean choix = attendu.getValue();
                attendu.getItems().setAll(true, false); // redessine la liste avec les mots du capteur
                attendu.setValue(null);
                attendu.setValue(choix == null ? Boolean.TRUE : choix);
            });
            if (!capteurs.isEmpty()) {
                capteur.setValue(capteurs.get(0));
            }
            attendu.setValue(Boolean.TRUE);
            champs.getChildren().addAll(capteur, attendu);
        }

        @Override
        Condition creer() {
            if (capteur.getValue() == null) {
                throw new IllegalArgumentException(Messages.t("createur.choisissezCapteur"));
            }
            return new ConditionDetection(capteur.getValue(), attendu.getValue());
        }
    }

    /** « Température salon > 23 °C » */
    private static final class EditeurMesure extends EditeurCondition {

        final ComboBox<CapteurNumerique> capteur = new ComboBox<>();
        final ComboBox<Comparateur> comparateur = new ComboBox<>();
        final Spinner<Double> seuil = new Spinner<>();
        final Label unite = new Label();

        EditeurMesure(List<CapteurNumerique> capteurs) {
            super(Messages.t("createur.cond.mesure"));
            capteur.getItems().setAll(capteurs);
            capteur.setConverter(convertisseur());
            capteur.setPrefWidth(240);
            comparateur.getItems().setAll(Comparateur.values());
            comparateur.setValue(Comparateur.SUPERIEUR);
            comparateur.setPrefWidth(70);
            seuil.setEditable(true);
            seuil.setPrefWidth(100);
            unite.setMinWidth(Region.USE_PREF_SIZE);
            capteur.valueProperty().addListener((obs, ancien, nouveau) -> configurer(nouveau));
            if (!capteurs.isEmpty()) {
                capteur.setValue(capteurs.get(0));
            }
            champs.getChildren().addAll(capteur, comparateur, seuil, unite);
        }

        // Le seuil est borné à ce que le capteur peut mesurer, et part de sa mesure actuelle.
        private void configurer(CapteurNumerique choisi) {
            if (choisi == null) {
                return;
            }
            double pas = choisi.getValeurMax() - choisi.getValeurMin() > 1000 ? 50 : 0.5;
            seuil.setValueFactory(new SpinnerValueFactory.DoubleSpinnerValueFactory(
                    choisi.getValeurMin(), choisi.getValeurMax(), Math.round(choisi.getMesure()), pas));
            unite.setText(choisi.getUnite());
        }

        @Override
        Condition creer() {
            if (capteur.getValue() == null) {
                throw new IllegalArgumentException(Messages.t("createur.choisissezCapteur"));
            }
            return new ConditionSeuil(capteur.getValue(), comparateur.getValue(), seuil.getValue());
        }
    }

    /** « heure entre 22:00 et 06:00 » */
    private static final class EditeurHeure extends EditeurCondition {

        final Spinner<Integer> heureDebut = spinnerHeure(22);
        final Spinner<Integer> minuteDebut = spinnerMinute();
        final Spinner<Integer> heureFin = spinnerHeure(6);
        final Spinner<Integer> minuteFin = spinnerMinute();

        EditeurHeure() {
            super(Messages.t("createur.cond.heure"));
            champs.getChildren().addAll(new Label(Messages.t("createur.entre")), heureDebut, new Label(":"), minuteDebut,
                    new Label(Messages.t("createur.et")), heureFin, new Label(":"), minuteFin);
        }

        @Override
        Condition creer() {
            return new ConditionHeure(LocalTime.of(heureDebut.getValue(), minuteDebut.getValue()),
                    LocalTime.of(heureFin.getValue(), minuteFin.getValue()));
        }
    }

    /** « Lampe du couloir : allumé » */
    private static final class EditeurEtat extends EditeurCondition {

        final ComboBox<Appareil> appareil = new ComboBox<>();
        final ComboBox<EtatAppareil> etat = new ComboBox<>();

        EditeurEtat(List<Appareil> appareils) {
            super(Messages.t("createur.cond.etat"));
            appareil.getItems().setAll(appareils);
            appareil.setConverter(convertisseur());
            appareil.setPrefWidth(240);
            appareil.setVisibleRowCount(12);
            etat.getItems().setAll(EtatAppareil.values());
            etat.setValue(EtatAppareil.ALLUME);
            etat.setConverter(Libelles.convertisseur(Libelles::etat));
            if (!appareils.isEmpty()) {
                appareil.setValue(appareils.get(0));
            }
            champs.getChildren().addAll(appareil, new Label(Messages.t("createur.est")), etat);
        }

        @Override
        Condition creer() {
            if (appareil.getValue() == null) {
                throw new IllegalArgumentException(Messages.t("createur.choisissezAppareil"));
            }
            return new ConditionEtatAppareil(appareil.getValue(), etat.getValue());
        }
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
     * Règle une condition de détection, comme si l'utilisateur la choisissait.
     *
     * @param capteur   le capteur
     * @param detection {@code true} pour « détecte », {@code false} pour « ne détecte rien »
     */
    public void choisirDetection(CapteurBinaire capteur, boolean detection) {
        choixType.setValue(editeurDetection);
        editeurDetection.capteur.setValue(capteur);
        editeurDetection.attendu.setValue(detection);
    }

    /**
     * Règle une condition sur la mesure d'un capteur.
     *
     * @param capteur     le capteur
     * @param comparateur la comparaison
     * @param seuil       le seuil
     */
    public void choisirMesure(CapteurNumerique capteur, Comparateur comparateur, double seuil) {
        choixType.setValue(editeurMesure);
        editeurMesure.capteur.setValue(capteur);
        editeurMesure.comparateur.setValue(comparateur);
        editeurMesure.seuil.getValueFactory().setValue(seuil);
    }

    /**
     * Règle une condition de plage horaire.
     *
     * @param debut début de la plage (minutes multiples de 5)
     * @param fin   fin de la plage (minutes multiples de 5)
     */
    public void choisirPlageHoraire(LocalTime debut, LocalTime fin) {
        choixType.setValue(editeurHeure);
        editeurHeure.heureDebut.getValueFactory().setValue(debut.getHour());
        editeurHeure.minuteDebut.getValueFactory().setValue(debut.getMinute());
        editeurHeure.heureFin.getValueFactory().setValue(fin.getHour());
        editeurHeure.minuteFin.getValueFactory().setValue(fin.getMinute());
    }

    /**
     * Règle une condition sur l'état d'un appareil.
     *
     * @param appareil l'appareil
     * @param etat     l'état attendu
     */
    public void choisirEtat(Appareil appareil, EtatAppareil etat) {
        choixType.setValue(editeurEtat);
        editeurEtat.appareil.setValue(appareil);
        editeurEtat.etat.setValue(etat);
    }

    /**
     * Coche ou décoche « vraie depuis au moins ... min » pour la prochaine condition ajoutée.
     *
     * @param minutes la durée, ou {@code null} pour décocher
     */
    public void choisirDepuis(Integer minutes) {
        depuis.setSelected(minutes != null);
        if (minutes != null) {
            minutesDepuis.getValueFactory().setValue(minutes);
        }
    }

    /** Clique sur « Ajouter la condition ». */
    public void cliquerAjouterCondition() {
        ajouterCondition();
    }

    /**
     * Choisit comment réunir les conditions.
     *
     * @param ou {@code true} pour OU (une seule suffit), {@code false} pour ET (toutes)
     */
    public void choisirOu(boolean ou) {
        (ou ? lienOu : lienEt).setSelected(true);
    }

    /**
     * Retourne la liste des cibles de la partie ALORS.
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
     * Retourne le champ de valeur de l'action (niveau, consigne).
     *
     * @return le champ numérique
     */
    public Spinner<Double> getChoixValeur() {
        return choixValeur;
    }

    /**
     * Retourne la liste des priorités.
     *
     * @return la liste déroulante
     */
    public ComboBox<Priorite> getChoixPriorite() {
        return choixPriorite;
    }

    /**
     * Retourne le champ du délai d'anti-rebond, en minutes.
     *
     * @return le champ numérique
     */
    public Spinner<Integer> getChoixAntiRebond() {
        return choixAntiRebond;
    }

    /** Clique sur « Enregistrer la règle ». */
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
     * Retourne le nombre de conditions déjà ajoutées au brouillon.
     *
     * @return le nombre de conditions
     */
    public int getNombreConditions() {
        return conditions.size();
    }

    /**
     * Retourne le texte de l'aperçu.
     *
     * @return par exemple {@code "Aperçu :  SI ... ALORS ..."}
     */
    public String getApercu() {
        return apercu.getText();
    }
}
