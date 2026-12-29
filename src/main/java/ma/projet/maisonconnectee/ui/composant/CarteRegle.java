package ma.projet.maisonconnectee.ui.composant;

import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

import javafx.animation.PauseTransition;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.RegleBloqueeEvenement;
import ma.projet.maisonconnectee.regle.RegleDeclencheeEvenement;

/**
 * Carte d'une règle dans l'écran « Règles » (T6.4) : son nom, sa priorité, un interrupteur pour
 * l'activer ou la désactiver, ses parties SI et ALORS, et son état (nombre de déclenchements,
 * attente éventuelle).
 *
 * <p>Comme la carte d'un scénario, elle ne supprime rien elle-même : elle prévient le contrôleur
 * par une <b>fonction de rappel</b> ({@link Consumer}). Elle s'illumine brièvement chaque fois que
 * la règle agit, pour qu'on voie la maison réagir.
 */
public class CarteRegle extends VBox {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final PseudoClass DESACTIVEE = PseudoClass.getPseudoClass("desactivee");
    private static final PseudoClass EN_ATTENTE = PseudoClass.getPseudoClass("en-attente");
    private static final PseudoClass DECLENCHEE = PseudoClass.getPseudoClass("declenchee");

    private final Regle regle;
    private final Interrupteur interrupteur = new Interrupteur();
    private final Label statut = new Label();
    private final Label attente = new Label();
    private final PauseTransition finEclat = new PauseTransition(Duration.seconds(1.6));
    private String derniereErreur;

    /**
     * Crée la carte.
     *
     * @param regle     la règle affichée
     * @param supprimer appelé quand on clique sur « Supprimer », ou {@code null} pour cacher le bouton
     */
    public CarteRegle(Regle regle, Consumer<Regle> supprimer) {
        this.regle = regle;
        getStyleClass().addAll("carte", "carte-regle");

        // En-tête : pastille, nom, délai, priorité, interrupteur
        Label pastille = new Label(regle.getNom().substring(0, 1).toUpperCase());
        pastille.getStyleClass().addAll("pastille", "pastille-" + switch (regle.getPriorite()) {
            case HAUTE -> "rose";
            case NORMALE -> "violet";
            case BASSE -> "cyan";
        });
        Label nom = new Label(regle.getNom());
        nom.getStyleClass().add("titre-carte");
        Label delai = new Label(Messages.t("regle.antiRebond", formater(regle.getAntiRebond())));
        delai.getStyleClass().add("texte-secondaire");
        delai.setTooltip(new Tooltip(Messages.t("regle.antiRebond.aide")));
        VBox titres = new VBox(2, nom, delai);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label priorite = new Label(Messages.t("regle.priorite",
                Libelles.priorite(regle.getPriorite()).toLowerCase(Messages.locale())));
        priorite.getStyleClass().addAll("badge-priorite", "priorite-" + regle.getPriorite().name().toLowerCase());
        interrupteur.setSelectionne(regle.isActive());
        Tooltip.install(interrupteur, new Tooltip(Messages.t("regle.interrupteur")));
        interrupteur.selectionneProperty().addListener((obs, ancien, active) -> {
            regle.setActive(active);
            mettreAJour();
        });
        HBox entete = new HBox(12, pastille, titres, espace, priorite, interrupteur);
        entete.setAlignment(Pos.CENTER_LEFT);

        // SI ... ALORS ...
        VBox corps = new VBox(8,
                ligne(Messages.t("regle.si"), "mot-cle-si", Libelles.condition(regle.getCondition())),
                ligne(Messages.t("regle.alors"), "mot-cle-alors", Libelles.action(regle.getAction())));
        corps.getStyleClass().add("corps-regle");

        // Bandeau d'attente (T6.5), affiché seulement quand un appareil est réservé par une autre règle
        attente.getStyleClass().add("bandeau-attente");
        attente.setWrapText(true);
        attente.setMaxWidth(Double.MAX_VALUE);

        // Pied : état de la règle, suppression
        statut.getStyleClass().add("texte-secondaire");
        Region espacePied = new Region();
        HBox.setHgrow(espacePied, Priority.ALWAYS);
        Button boutonSupprimer = new Button(Messages.t("commun.supprimer"));
        boutonSupprimer.getStyleClass().addAll("bouton-lien", "bouton-supprimer");
        boutonSupprimer.setMinWidth(Region.USE_PREF_SIZE);
        boutonSupprimer.setOnAction(e -> supprimer.accept(regle));
        // Sans droit de suppression (habitant), le bouton n'est pas affiché.
        boutonSupprimer.setVisible(supprimer != null);
        boutonSupprimer.setManaged(supprimer != null);
        HBox pied = new HBox(10, statut, espacePied, boutonSupprimer);
        pied.setAlignment(Pos.CENTER_LEFT);
        pied.getStyleClass().add("pied-regle");

        getChildren().addAll(entete, corps, attente, pied);
        finEclat.setOnFinished(e -> pseudoClassStateChanged(DECLENCHEE, false));
        mettreAJour();
    }

    // Une ligne « SI condition » ou « ALORS action », avec le mot-clé en pastille colorée.
    private static HBox ligne(String motCle, String style, String texte) {
        Label cle = new Label(motCle);
        cle.getStyleClass().addAll("mot-cle", style);
        cle.setMinWidth(Region.USE_PREF_SIZE);
        Label description = new Label(texte);
        description.getStyleClass().add("ligne-action");
        description.setWrapText(true);
        description.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(description, Priority.ALWAYS);
        HBox ligne = new HBox(10, cle, description);
        ligne.setAlignment(Pos.TOP_LEFT);
        return ligne;
    }

    /** Relit l'état de la règle : active ou non, déclenchements, attente (T6.5). */
    public void mettreAJour() {
        if (interrupteur.isSelectionne() != regle.isActive()) {
            interrupteur.setSelectionne(regle.isActive());
        }
        pseudoClassStateChanged(DESACTIVEE, !regle.isActive());

        int fois = regle.getNombreDeclenchements();
        String texte;
        if (!regle.isActive()) {
            texte = Messages.t("regle.desactivee");
        } else if (fois == 0) {
            texte = Messages.t("regle.jamais");
        } else {
            texte = Messages.t("regle.declenchee", fois, regle.getDernierDeclenchement().map(HEURE::format).orElse("?"));
        }
        if (derniereErreur != null && regle.isActive()) {
            texte += "  ⚠ " + derniereErreur;
        }
        statut.setText(texte);

        RegleBloqueeEvenement blocage = regle.getBlocage().orElse(null);
        boolean enAttente = blocage != null && regle.isActive();
        pseudoClassStateChanged(EN_ATTENTE, enAttente);
        attente.setVisible(enAttente);
        attente.setManaged(enAttente);
        if (enAttente) {
            attente.setText("⏳ " + Messages.t("regle.enAttente", Libelles.cite(blocage.appareil().getNom()),
                    Libelles.cite(blocage.bloquante().getNom())));
        }
    }

    /**
     * Fait briller la carte : la règle vient d'agir.
     *
     * @param evenement le déclenchement à signaler
     */
    public void signalerDeclenchement(RegleDeclencheeEvenement evenement) {
        derniereErreur = evenement.reussie() ? null : evenement.erreur();
        mettreAJour();
        pseudoClassStateChanged(DECLENCHEE, true);
        finEclat.playFromStart();
    }

    // 5 min, 1 h, 1 h 30, ou « aucun » pour un délai nul.
    private static String formater(java.time.Duration duree) {
        long minutes = duree.toMinutes();
        if (minutes == 0) {
            return Messages.t("regle.antiRebond.aucun");
        }
        return Libelles.duree(duree);
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne la règle affichée.
     *
     * @return la règle
     */
    public Regle getRegle() {
        return regle;
    }

    /**
     * Retourne l'interrupteur qui active la règle.
     *
     * @return l'interrupteur
     */
    public Interrupteur getInterrupteur() {
        return interrupteur;
    }

    /**
     * Retourne le texte d'état affiché en bas de la carte.
     *
     * @return par exemple {@code "Déclenchée 2 fois · dernière à 23:12"}
     */
    public String getTexteStatut() {
        return statut.getText();
    }

    /**
     * Retourne le texte d'attente (T6.5).
     *
     * @return le texte, ou une chaîne vide si la règle n'attend pas
     */
    public String getTexteAttente() {
        return attente.isVisible() ? attente.getText() : "";
    }
}
