package ma.projet.maisonconnectee.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import ma.projet.maisonconnectee.ui.composant.CarteAppareil;
import ma.projet.maisonconnectee.ui.modele.AppareilVM;

/**
 * Contrôleur de l'écran « Pièces &amp; Appareils » (T3.2).
 *
 * <p>Pour chaque pièce de la maison, il affiche un en-tête (nom, nombre d'appareils allumés,
 * puissance) et une carte par appareil. Il s'abonne au {@code TicTacEvenement} de l'horloge
 * (phase 2) pour rafraîchir les cartes pendant la simulation : les mesures des capteurs
 * évoluent sous les yeux de l'utilisateur.
 */
public class ControleurPieces implements EcranRafraichissable {

    private final ContexteApplication contexte;
    private final List<AppareilVM> viewModels = new ArrayList<>();
    private final Map<Piece, Label> resumesPieces = new LinkedHashMap<>();

    @FXML
    private VBox listePieces;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurPieces(ContexteApplication contexte) {
        this.contexte = contexte;
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        for (Piece piece : contexte.getMaison().getPieces()) {
            listePieces.getChildren().add(creerSection(piece));
        }
        rafraichirResumes();

        // L'horloge publie depuis son propre fil d'exécution ; JavaFX n'autorise à modifier
        // l'écran que depuis son fil à lui : Platform.runLater() y transfère le travail.
        contexte.getBusEcrans().abonner(TicTacEvenement.class, e -> Platform.runLater(this::rafraichir));
    }

    private VBox creerSection(Piece piece) {
        Label nom = new Label(piece.getNom());
        nom.getStyleClass().add("titre-piece");
        Label resume = new Label();
        resume.getStyleClass().add("resume-piece");
        resumesPieces.put(piece, resume);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox entete = new HBox(12, nom, espace, resume);
        entete.setAlignment(Pos.BASELINE_LEFT);

        FlowPane cartes = new FlowPane();
        cartes.getStyleClass().add("grille-cartes");
        for (Appareil appareil : piece.getAppareils()) {
            AppareilVM vm = new AppareilVM(appareil);
            viewModels.add(vm);
            // Toute action sur une carte met à jour le résumé de la pièce (puissance...).
            vm.puissanceProperty().addListener((obs, ancien, nouveau) -> rafraichirResumes());
            cartes.getChildren().add(new CarteAppareil(vm));
        }

        VBox section = new VBox(12, entete, cartes);
        section.getStyleClass().add("section-piece");
        return section;
    }

    /** Relit tous les appareils (après un battement, ou quand on revient sur l'écran). */
    @Override
    public void rafraichir() {
        viewModels.forEach(AppareilVM::rafraichir);
        rafraichirResumes();
    }

    private void rafraichirResumes() {
        resumesPieces.forEach((piece, label) -> {
            long allumes = piece.getAppareils(Allumable.class).stream().filter(Allumable::estAllume).count();
            label.setText(Messages.t("pieces.resume", piece.getAppareils().size(), allumes,
                    String.format(Locale.ROOT, "%.0f", piece.getPuissanceActuelle())));
        });
    }

    /**
     * Retourne les ViewModels de tous les appareils affichés (utile pour les tests).
     *
     * @return une liste non modifiable
     */
    public List<AppareilVM> getViewModels() {
        return List.copyOf(viewModels);
    }
}
