package ma.projet.maisonconnectee.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.service.FiltreAppareils;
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
    // Pour la recherche : la carte de chaque appareil et la section de chaque pièce.
    private final Map<Appareil, Node> cartesAppareils = new LinkedHashMap<>();
    private final Map<Piece, Node> sections = new LinkedHashMap<>();

    @FXML
    private VBox listePieces;
    @FXML
    private TextField champRecherche;
    @FXML
    private ComboBox<Piece> filtrePiece;
    @FXML
    private ComboBox<TypeAppareil> filtreType;
    @FXML
    private ComboBox<FiltreAppareils.Etat> filtreEtat;
    @FXML
    private Label resultatFiltre;
    @FXML
    private Label aucunResultat;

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
            VBox section = creerSection(piece);
            sections.put(piece, section);
            listePieces.getChildren().add(section);
        }
        rafraichirResumes();
        initialiserFiltres();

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
            CarteAppareil carte = new CarteAppareil(vm);
            cartesAppareils.put(appareil, carte);
            cartes.getChildren().add(carte);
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
        // Le filtre « allumés / éteints » suit les changements d'état pendant la simulation.
        if (filtreEtat != null && filtreEtat.getValue() != FiltreAppareils.Etat.TOUS) {
            filtrer();
        }
    }

    // ----- Recherche et filtres -----

    private void initialiserFiltres() {
        filtrePiece.getItems().add(null);
        filtrePiece.getItems().addAll(contexte.getMaison().getPieces());
        filtrePiece.setConverter(Libelles.convertisseur(Piece::getNom, Messages.t("filtres.toutesPieces")));
        filtreType.getItems().add(null);
        filtreType.getItems().addAll(TypeAppareil.values());
        filtreType.setConverter(Libelles.convertisseur(Libelles::type, Messages.t("filtres.tousTypes")));
        filtreEtat.getItems().addAll(FiltreAppareils.Etat.values());
        filtreEtat.setConverter(Libelles.convertisseur(e -> Messages.t("filtres.etat." + e.name()), ""));
        filtrePiece.getSelectionModel().selectFirst();
        filtreType.getSelectionModel().selectFirst();
        filtreEtat.getSelectionModel().selectFirst();
        // La liste se filtre pendant la saisie ; les critères se combinent.
        champRecherche.textProperty().addListener((obs, a, n) -> filtrer());
        filtrePiece.valueProperty().addListener((obs, a, n) -> filtrer());
        filtreType.valueProperty().addListener((obs, a, n) -> filtrer());
        filtreEtat.valueProperty().addListener((obs, a, n) -> filtrer());
        filtrer();
    }

    /**
     * Applique la recherche et les filtres : cache les cartes qui ne correspondent pas, et les
     * pièces dont aucune carte ne reste visible.
     */
    public void filtrer() {
        FiltreAppareils filtre = new FiltreAppareils(champRecherche.getText(), filtrePiece.getValue(),
                filtreType.getValue(), filtreEtat.getValue());
        int visibles = 0;
        for (Map.Entry<Appareil, Node> entree : cartesAppareils.entrySet()) {
            boolean garde = filtre.test(entree.getKey());
            entree.getValue().setVisible(garde);
            entree.getValue().setManaged(garde);
            visibles += garde ? 1 : 0;
        }
        for (Map.Entry<Piece, Node> entree : sections.entrySet()) {
            Piece piece = entree.getKey();
            boolean garde = !filtre.estActif() && (filtre.piece() == null || filtre.piece() == piece)
                    || piece.getAppareils().stream().anyMatch(filtre);
            entree.getValue().setVisible(garde);
            entree.getValue().setManaged(garde);
        }
        resultatFiltre.setText(Messages.t("filtres.resultat", visibles, cartesAppareils.size()));
        aucunResultat.setVisible(visibles == 0 && filtre.estActif());
        aucunResultat.setManaged(visibles == 0 && filtre.estActif());
    }


    /**
     * Retourne le champ de recherche (utile pour les tests).
     *
     * @return le champ texte
     */
    public TextField getChampRecherche() {
        return champRecherche;
    }

    /**
     * Retourne le filtre par état (utile pour les tests).
     *
     * @return la liste déroulante
     */
    public ComboBox<FiltreAppareils.Etat> getFiltreEtat() {
        return filtreEtat;
    }

    /**
     * Indique si la carte d'un appareil est affichée (après recherche et filtres).
     *
     * @param appareil l'appareil
     * @return {@code true} si sa carte est visible
     */
    public boolean estAffiche(Appareil appareil) {
        Node carte = cartesAppareils.get(appareil);
        return carte != null && carte.isVisible();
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
