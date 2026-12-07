package ma.projet.maisonconnectee.ui.composant;

import java.util.Locale;

import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Reglable;
import ma.projet.maisonconnectee.ui.modele.AppareilVM;

/**
 * Carte qui affiche et pilote un appareil (T3.2).
 *
 * <p>La carte s'adapte aux <b>capacités</b> de l'appareil, sans connaître sa classe exacte :
 * <ul>
 *   <li>{@code Allumable} → un interrupteur on/off ;</li>
 *   <li>{@code Variable} → un curseur de 0 à 100 % (intensité, vitesse, ouverture) ;</li>
 *   <li>{@code Reglable} → un curseur de consigne en °C, avec les bornes de l'appareil ;</li>
 *   <li>serrure → un interrupteur « verrouillée » ;</li>
 *   <li>capteur → sa dernière mesure, en grand.</li>
 * </ul>
 * Tous les contrôles sont <b>liés</b> (binding bidirectionnel) aux propriétés de
 * l'{@link AppareilVM} : agir sur un contrôle modifie le vrai appareil, et un changement de
 * l'appareil se voit aussitôt sur la carte.
 */
public class CarteAppareil extends VBox {

    private static final PseudoClass ALLUME = PseudoClass.getPseudoClass("allume");

    private final AppareilVM vm;

    /**
     * Construit la carte d'un appareil.
     *
     * @param vm le ViewModel de l'appareil
     */
    public CarteAppareil(AppareilVM vm) {
        this.vm = vm;
        Appareil appareil = vm.getAppareil();
        getStyleClass().add("carte-appareil");

        // ----- En-tête : icône, nom, état, interrupteur -----
        Label icone = new Label(Icones.de(appareil.getType()));
        icone.getStyleClass().add("icone-appareil");

        Label nom = new Label(appareil.getNom());
        nom.getStyleClass().add("nom-appareil");
        // Nom complet au survol, utile quand il est trop long pour la carte.
        nom.setTooltip(new Tooltip(appareil.getNom() + " — " + Libelles.type(appareil.getType())));
        // Sous le nom : les détails (« intensité 50 % »), ou le type pour un capteur, dont la
        // mesure est affichée en grand plus bas.
        Label details = new Label();
        details.getStyleClass().add("details-appareil");
        if (vm.estCapteur()) {
            details.setText(Libelles.type(appareil.getType()));
        } else {
            details.textProperty().bind(vm.detailsProperty());
        }
        VBox textes = new VBox(2, nom, details);
        HBox.setHgrow(textes, Priority.ALWAYS);

        HBox entete = new HBox(12, icone, textes);
        entete.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(entete);

        if (vm.estAllumable()) {
            Interrupteur interrupteur = new Interrupteur();
            interrupteur.selectionneProperty().bindBidirectional(vm.allumeProperty());
            entete.getChildren().add(interrupteur);
            // La carte s'illumine quand l'appareil est allumé (style « :allume » dans le CSS).
            vm.allumeProperty().addListener((obs, ancien, actif) -> pseudoClassStateChanged(ALLUME, actif));
            pseudoClassStateChanged(ALLUME, vm.allumeProperty().get());
        } else if (vm.estSerrure()) {
            Interrupteur interrupteur = new Interrupteur();
            interrupteur.selectionneProperty().bindBidirectional(vm.verrouilleProperty());
            entete.getChildren().add(interrupteur);
        }

        // ----- Réglages selon les capacités -----
        if (vm.estVariable()) {
            getChildren().add(ligneNiveau(libelleNiveau(appareil.getType())));
        }
        if (vm.estReglable()) {
            getChildren().add(ligneConsigne(vm.getReglable()));
        }
        if (vm.estCapteur()) {
            Label mesure = new Label();
            mesure.getStyleClass().add("mesure-capteur");
            mesure.textProperty().bind(vm.detailsProperty());
            getChildren().add(mesure);
        }

        // ----- Pied : puissance consommée en ce moment -----
        Label puissance = new Label();
        puissance.getStyleClass().add("puissance-appareil");
        puissance.textProperty().bind(Bindings.concat("⚡ ", vm.puissanceProperty()));
        getChildren().add(puissance);
    }

    private HBox ligneNiveau(String libelle) {
        Slider curseur = new Slider(0, 100, vm.niveauProperty().get());
        curseur.setBlockIncrement(10);
        curseur.valueProperty().bindBidirectional(vm.niveauProperty());
        Label valeur = new Label();
        valeur.textProperty().bind(Bindings.createStringBinding(
                () -> Math.round(vm.niveauProperty().get()) + " %", vm.niveauProperty()));
        return ligneReglage(libelle, curseur, valeur);
    }

    private HBox ligneConsigne(Reglable reglable) {
        Slider curseur = new Slider(reglable.getValeurMin(), reglable.getValeurMax(), reglable.getValeurCible());
        curseur.setBlockIncrement(0.5);
        curseur.valueProperty().bindBidirectional(vm.consigneProperty());
        Label valeur = new Label();
        valeur.textProperty().bind(Bindings.createStringBinding(
                () -> String.format(Locale.ROOT, "%.1f %s", vm.consigneProperty().get(), reglable.getUnite()),
                vm.consigneProperty()));
        return ligneReglage(Messages.t("appareil.consigne"), curseur, valeur);
    }

    private static HBox ligneReglage(String libelle, Slider curseur, Label valeur) {
        Label nom = new Label(libelle);
        nom.getStyleClass().add("libelle-reglage");
        valeur.getStyleClass().add("valeur-reglage");
        // Les textes gardent leur taille ; c'est le curseur qui prend (ou cède) la place restante.
        nom.setMinWidth(Region.USE_PREF_SIZE);
        valeur.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(curseur, Priority.ALWAYS);
        curseur.setMinWidth(40);
        curseur.setPrefWidth(120);
        curseur.setMaxWidth(Double.MAX_VALUE);
        HBox ligne = new HBox(10, nom, curseur, valeur);
        ligne.setAlignment(Pos.CENTER_LEFT);
        return ligne;
    }

    private static String libelleNiveau(TypeAppareil type) {
        return switch (type) {
            case VENTILATEUR -> Messages.t("appareil.vitesse");
            case VOLET -> Messages.t("appareil.ouverture");
            default -> Messages.t("appareil.intensite");
        };
    }

    /**
     * Retourne le ViewModel affiché par cette carte.
     *
     * @return le ViewModel
     */
    public AppareilVM getVm() {
        return vm;
    }
}
