package ma.projet.maisonconnectee.ui;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.export.ExportCsv;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.persistance.PersistanceException;
import ma.projet.maisonconnectee.securite.AccesRefuseException;
import ma.projet.maisonconnectee.securite.Permission;
import ma.projet.maisonconnectee.securite.Role;
import ma.projet.maisonconnectee.securite.ServiceUtilisateurs;
import ma.projet.maisonconnectee.securite.Utilisateur;
import ma.projet.maisonconnectee.service.FiltreAppareils;
import ma.projet.maisonconnectee.service.ServiceAdministration;

/**
 * Contrôleur de l'écran « Administration » : CRUD complet (créer, lister, modifier, supprimer)
 * des <b>pièces</b>, des <b>appareils</b> et des <b>comptes</b>.
 *
 * <p>Le contrôleur ne fait qu'afficher et transmettre : les droits et les règles de gestion sont
 * vérifiés par {@link ServiceAdministration} et {@link ServiceUtilisateurs}. Leurs refus
 * ({@link IllegalArgumentException}, {@link AccesRefuseException}) sont affichés sous le
 * formulaire. Chaque suppression est confirmée.
 */
public class ControleurAdministration {

    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ContexteApplication contexte;
    private final ServiceAdministration service;
    // Confirmation avant suppression ; les tests la remplacent pour ne pas ouvrir de fenêtre.
    private Predicate<String> confirmation = ControleurAdministration::demanderConfirmation;

    @FXML
    private Label message;
    @FXML
    private TabPane onglets;

    // Pièces
    @FXML
    private TableView<Piece> tablePieces;
    @FXML
    private TableColumn<Piece, String> colPieceNom;
    @FXML
    private TableColumn<Piece, Number> colPieceAppareils;
    @FXML
    private TableColumn<Piece, String> colPiecePuissance;
    @FXML
    private Label titreFormPiece;
    @FXML
    private TextField champPieceNom;
    @FXML
    private Label erreurPiece;
    @FXML
    private Button boutonSupprimerPiece;

    // Appareils
    @FXML
    private TextField champRecherche;
    @FXML
    private ComboBox<Piece> filtrePiece;
    @FXML
    private ComboBox<TypeAppareil> filtreType;
    @FXML
    private ComboBox<FiltreAppareils.Etat> filtreEtat;
    @FXML
    private TableView<Appareil> tableAppareils;
    @FXML
    private TableColumn<Appareil, Number> colAppNumero;
    @FXML
    private TableColumn<Appareil, String> colAppNom;
    @FXML
    private TableColumn<Appareil, String> colAppPiece;
    @FXML
    private TableColumn<Appareil, String> colAppType;
    @FXML
    private TableColumn<Appareil, String> colAppEtat;
    @FXML
    private Label titreFormAppareil;
    @FXML
    private TextField champAppNom;
    @FXML
    private ComboBox<Piece> choixAppPiece;
    @FXML
    private ComboBox<TypeAppareil> choixAppType;
    @FXML
    private Label erreurAppareil;
    @FXML
    private Button boutonSupprimerAppareil;
    @FXML
    private Label compteAppareils;

    // Comptes
    @FXML
    private TableView<Utilisateur> tableComptes;
    @FXML
    private TableColumn<Utilisateur, String> colCompteIdentifiant;
    @FXML
    private TableColumn<Utilisateur, String> colCompteNom;
    @FXML
    private TableColumn<Utilisateur, String> colCompteRole;
    @FXML
    private TableColumn<Utilisateur, String> colCompteActif;
    @FXML
    private TableColumn<Utilisateur, String> colCompteConnexion;
    @FXML
    private Label titreFormCompte;
    @FXML
    private TextField champCompteIdentifiant;
    @FXML
    private TextField champCompteNom;
    @FXML
    private ComboBox<Role> choixCompteRole;
    @FXML
    private CheckBox caseCompteActif;
    @FXML
    private Label libelleMotDePasse;
    @FXML
    private PasswordField champCompteMotDePasse;
    @FXML
    private Label erreurCompte;
    @FXML
    private Button boutonSupprimerCompte;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurAdministration(ContexteApplication contexte) {
        this.contexte = contexte;
        this.service = contexte.getAdministration();
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        // Seconde barrière : même si l'écran était ouvert par erreur, rien n'y est possible.
        if (!contexte.peut(Permission.ADMINISTRER)) {
            onglets.setDisable(true);
            afficherMessage("⚠  " + new AccesRefuseException(contexte.getUtilisateur(), Permission.ADMINISTRER)
                    .getMessage());
            return;
        }
        initialiserPieces();
        initialiserAppareils();
        initialiserComptes();
        onglets.getSelectionModel().select(contexte.getOngletAdministration());
        onglets.getSelectionModel().selectedIndexProperty().addListener((obs, ancien, nouveau) ->
                contexte.setOngletAdministration(nouveau.intValue()));
    }

    // ===================== Pièces =====================

    private void initialiserPieces() {
        colPieceNom.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNom()));
        colPieceAppareils.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAppareils().size()));
        colPiecePuissance.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.ROOT, "%.0f W", c.getValue().getPuissanceActuelle())));
        tablePieces.getSelectionModel().selectedItemProperty().addListener((obs, ancienne, piece) ->
                remplirPiece(piece));
        tablePieces.setItems(FXCollections.observableArrayList(contexte.getMaison().getPieces()));
        remplirPiece(null);
    }

    private void remplirPiece(Piece piece) {
        titreFormPiece.setText(Messages.t(piece == null ? "admin.piece.nouvelle" : "admin.piece.modifier"));
        champPieceNom.setText(piece == null ? "" : piece.getNom());
        boutonSupprimerPiece.setDisable(piece == null);
        masquer(erreurPiece);
    }

    @FXML
    private void nouvellePiece() {
        tablePieces.getSelectionModel().clearSelection();
        remplirPiece(null);
        champPieceNom.requestFocus();
    }

    @FXML
    private void enregistrerPiece() {
        Piece selection = tablePieces.getSelectionModel().getSelectedItem();
        executer(erreurPiece, () -> {
            if (selection == null) {
                Piece piece = service.creerPiece(champPieceNom.getText());
                return Messages.t("admin.piece.creee", piece.getNom());
            }
            service.renommerPiece(selection, champPieceNom.getText());
            return Messages.t("admin.piece.modifiee", selection.getNom());
        }, true);
    }

    @FXML
    private void supprimerPiece() {
        Piece piece = tablePieces.getSelectionModel().getSelectedItem();
        if (piece == null || !confirmation.test(Messages.t("admin.piece.confirmer", piece.getNom()))) {
            return;
        }
        executer(erreurPiece, () -> {
            service.supprimerPiece(piece);
            return Messages.t("admin.piece.supprimee", piece.getNom());
        }, true);
    }

    // ===================== Appareils =====================

    private void initialiserAppareils() {
        colAppNumero.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getId()));
        colAppNom.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNom()));
        colAppPiece.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getPiece().map(Piece::getNom).orElse("")));
        colAppType.setCellValueFactory(c -> new ReadOnlyStringWrapper(Libelles.type(c.getValue().getType())));
        colAppEtat.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue() instanceof Allumable a
                ? Messages.t(a.estAllume() ? "export.allume" : "export.eteint") : ""));

        // Filtres : la première valeur (null) signifie « toutes / tous ».
        List<Piece> pieces = contexte.getMaison().getPieces();
        filtrePiece.getItems().add(null);
        filtrePiece.getItems().addAll(pieces);
        filtrePiece.setConverter(Libelles.convertisseur(Piece::getNom, Messages.t("filtres.toutesPieces")));
        filtreType.getItems().add(null);
        filtreType.getItems().addAll(TypeAppareil.values());
        filtreType.setConverter(Libelles.convertisseur(Libelles::type, Messages.t("filtres.tousTypes")));
        filtreEtat.getItems().addAll(FiltreAppareils.Etat.values());
        filtreEtat.setConverter(Libelles.convertisseur(e -> Messages.t("filtres.etat." + e.name()), ""));
        filtrePiece.getSelectionModel().selectFirst();
        filtreType.getSelectionModel().selectFirst();
        filtreEtat.getSelectionModel().selectFirst();
        champRecherche.textProperty().addListener((obs, a, n) -> filtrerAppareils());
        filtrePiece.valueProperty().addListener((obs, a, n) -> filtrerAppareils());
        filtreType.valueProperty().addListener((obs, a, n) -> filtrerAppareils());
        filtreEtat.valueProperty().addListener((obs, a, n) -> filtrerAppareils());

        choixAppPiece.getItems().setAll(pieces);
        choixAppPiece.setConverter(Libelles.convertisseur(Piece::getNom, ""));
        choixAppType.getItems().setAll(TypeAppareil.values());
        choixAppType.setConverter(Libelles.convertisseur(Libelles::type, ""));
        tableAppareils.getSelectionModel().selectedItemProperty().addListener((obs, ancien, appareil) ->
                remplirAppareil(appareil));
        filtrerAppareils();
        remplirAppareil(null);
    }

    private FiltreAppareils filtre() {
        return new FiltreAppareils(champRecherche.getText(), filtrePiece.getValue(), filtreType.getValue(),
                filtreEtat.getValue());
    }

    private void filtrerAppareils() {
        List<Appareil> trouves = filtre().appliquer(contexte.getMaison());
        tableAppareils.setItems(FXCollections.observableArrayList(trouves));
        compteAppareils.setText(Messages.t("filtres.resultat", trouves.size(),
                contexte.getMaison().getAppareils().size()));
    }

    private void remplirAppareil(Appareil appareil) {
        titreFormAppareil.setText(Messages.t(appareil == null ? "admin.appareil.nouveau" : "admin.appareil.modifier"));
        champAppNom.setText(appareil == null ? "" : appareil.getNom());
        choixAppPiece.setValue(appareil == null ? null : appareil.getPiece().orElse(null));
        choixAppType.setValue(appareil == null ? null : appareil.getType());
        // Le type d'un appareil existant ne change pas : ce serait un autre appareil.
        choixAppType.setDisable(appareil != null);
        boutonSupprimerAppareil.setDisable(appareil == null);
        masquer(erreurAppareil);
    }

    @FXML
    private void nouvelAppareil() {
        tableAppareils.getSelectionModel().clearSelection();
        remplirAppareil(null);
        champAppNom.requestFocus();
    }

    @FXML
    private void enregistrerAppareil() {
        Appareil selection = tableAppareils.getSelectionModel().getSelectedItem();
        executer(erreurAppareil, () -> {
            if (selection == null) {
                Appareil appareil = service.creerAppareil(choixAppPiece.getValue(), choixAppType.getValue(),
                        champAppNom.getText());
                return Messages.t("admin.appareil.cree", appareil.getNom(), appareil.getPiece().map(Piece::getNom)
                        .orElse(""));
            }
            service.modifierAppareil(selection, champAppNom.getText(), choixAppPiece.getValue());
            return Messages.t("admin.appareil.modifie", selection.getNom());
        }, true);
    }

    @FXML
    private void supprimerAppareil() {
        Appareil appareil = tableAppareils.getSelectionModel().getSelectedItem();
        if (appareil == null || !confirmation.test(Messages.t("admin.appareil.confirmer", appareil.getNom()))) {
            return;
        }
        executer(erreurAppareil, () -> {
            service.supprimerAppareil(appareil);
            return Messages.t("admin.appareil.supprime", appareil.getNom());
        }, true);
    }

    @FXML
    private void exporterAppareils() {
        EnregistreurCsv.enregistrer(tableAppareils, "appareils.csv", ExportCsv.appareils(tableAppareils.getItems()))
                .ifPresent(this::afficherMessage);
    }

    // ===================== Comptes =====================

    private void initialiserComptes() {
        colCompteIdentifiant.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().identifiant()));
        colCompteNom.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().nomComplet()));
        colCompteRole.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                Messages.t("role." + c.getValue().role().name())));
        colCompteActif.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                Messages.t(c.getValue().actif() ? "commun.oui" : "commun.non")));
        colCompteConnexion.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().derniereConnexion() == null
                ? "—" : c.getValue().derniereConnexion().format(DATE_HEURE)));
        choixCompteRole.getItems().setAll(Role.values());
        choixCompteRole.setConverter(Libelles.convertisseur(r -> Messages.t("role." + r.name()), ""));
        tableComptes.getSelectionModel().selectedItemProperty().addListener((obs, ancien, compte) ->
                remplirCompte(compte));
        chargerComptes();
        remplirCompte(null);
    }

    private void chargerComptes() {
        Optional<ServiceUtilisateurs> comptes = contexte.getComptes();
        if (comptes.isEmpty()) {
            tableComptes.setDisable(true);
            return;
        }
        try {
            tableComptes.setItems(FXCollections.observableArrayList(comptes.get().lister(contexte.getUtilisateur())));
        } catch (PersistanceException | AccesRefuseException e) {
            afficherErreur(erreurCompte, e.getMessage());
        }
    }

    private void remplirCompte(Utilisateur compte) {
        titreFormCompte.setText(Messages.t(compte == null ? "admin.compte.nouveau" : "admin.compte.modifier"));
        champCompteIdentifiant.setText(compte == null ? "" : compte.identifiant());
        // L'identifiant d'un compte existant ne change pas.
        champCompteIdentifiant.setDisable(compte != null);
        champCompteNom.setText(compte == null ? "" : compte.nomComplet());
        choixCompteRole.setValue(compte == null ? Role.HABITANT : compte.role());
        caseCompteActif.setSelected(compte == null || compte.actif());
        caseCompteActif.setDisable(compte == null);
        champCompteMotDePasse.clear();
        libelleMotDePasse.setText(Messages.t(compte == null ? "admin.compte.motDePasse"
                : "admin.compte.nouveauMotDePasse"));
        boutonSupprimerCompte.setDisable(compte == null);
        masquer(erreurCompte);
    }

    @FXML
    private void nouveauCompte() {
        tableComptes.getSelectionModel().clearSelection();
        remplirCompte(null);
        champCompteIdentifiant.requestFocus();
    }

    @FXML
    private void enregistrerCompte() {
        Optional<ServiceUtilisateurs> comptes = contexte.getComptes();
        if (comptes.isEmpty()) {
            return;
        }
        Utilisateur selection = tableComptes.getSelectionModel().getSelectedItem();
        executer(erreurCompte, () -> {
            if (selection == null) {
                Utilisateur cree = comptes.get().creer(contexte.getUtilisateur(), champCompteIdentifiant.getText(),
                        champCompteNom.getText(), choixCompteRole.getValue(), champCompteMotDePasse.getText());
                return Messages.t("admin.compte.cree", cree.identifiant());
            }
            Utilisateur modifie = comptes.get().modifier(contexte.getUtilisateur(), selection.id(),
                    champCompteNom.getText(), choixCompteRole.getValue(), caseCompteActif.isSelected(),
                    champCompteMotDePasse.getText());
            return Messages.t("admin.compte.modifie", modifie.identifiant());
        }, false);
        chargerComptes();
    }

    @FXML
    private void supprimerCompte() {
        Optional<ServiceUtilisateurs> comptes = contexte.getComptes();
        Utilisateur compte = tableComptes.getSelectionModel().getSelectedItem();
        if (comptes.isEmpty() || compte == null
                || !confirmation.test(Messages.t("admin.compte.confirmer", compte.identifiant()))) {
            return;
        }
        executer(erreurCompte, () -> {
            comptes.get().supprimer(contexte.getUtilisateur(), compte.id());
            return Messages.t("admin.compte.supprime", compte.identifiant());
        }, false);
        chargerComptes();
    }

    // ===================== Outils =====================

    /** Une opération du service, qui retourne le message de succès. */
    @FunctionalInterface
    private interface Operation {
        String faire();
    }

    // Exécute une opération : en cas de refus, l'erreur s'affiche sous le formulaire ; en cas de
    // succès, le message s'affiche en haut et, si la maison a changé, les écrans sont reconstruits.
    private void executer(Label erreur, Operation operation, boolean maisonModifiee) {
        try {
            String succes = operation.faire();
            masquer(erreur);
            afficherMessage("✓  " + succes);
            if (maisonModifiee) {
                // Sauvegarde dans la base puis reconstruction des écrans (cet écran compris).
                contexte.structureModifiee(succes);
            }
        } catch (IllegalArgumentException | AccesRefuseException | PersistanceException e) {
            afficherErreur(erreur, e.getMessage());
        }
    }

    private void afficherMessage(String texte) {
        message.setText(texte);
        message.setManaged(true);
        message.setVisible(true);
    }

    private static void afficherErreur(Label erreur, String texte) {
        erreur.setText("⚠  " + texte);
        erreur.setManaged(true);
        erreur.setVisible(true);
    }

    private static void masquer(Label erreur) {
        erreur.setManaged(false);
        erreur.setVisible(false);
    }

    private static boolean demanderConfirmation(String question) {
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        alerte.setHeaderText(Messages.t("admin.confirmation"));
        return alerte.showAndWait().filter(ButtonType.YES::equals).isPresent();
    }


    // ----- Accès pour les tests -----

    /**
     * Remplace la confirmation avant suppression (les tests répondent sans ouvrir de fenêtre).
     *
     * @param reponse reçoit la question, répond {@code true} pour confirmer
     */
    public void setConfirmation(Predicate<String> reponse) {
        this.confirmation = reponse;
    }

    /**
     * Retourne la liste des appareils affichée (après recherche et filtres).
     *
     * @return la table des appareils
     */
    public TableView<Appareil> getTableAppareils() {
        return tableAppareils;
    }

    /**
     * Retourne le champ de recherche des appareils.
     *
     * @return le champ texte
     */
    public TextField getChampRecherche() {
        return champRecherche;
    }

    /**
     * Retourne le filtre par état des appareils.
     *
     * @return la liste déroulante
     */
    public ComboBox<FiltreAppareils.Etat> getFiltreEtat() {
        return filtreEtat;
    }

    /**
     * Retourne la table des comptes.
     *
     * @return la table
     */
    public TableView<Utilisateur> getTableComptes() {
        return tableComptes;
    }

    /**
     * Crée une pièce comme le ferait l'utilisateur : formulaire vide, nom saisi, « Enregistrer ».
     *
     * @param nom le nom de la pièce
     */
    public void creerPiece(String nom) {
        nouvellePiece();
        champPieceNom.setText(nom);
        enregistrerPiece();
    }

    /**
     * Sélectionne une pièce puis clique sur « Supprimer ».
     *
     * @param piece la pièce
     */
    public void supprimerPiece(Piece piece) {
        tablePieces.getSelectionModel().select(piece);
        supprimerPiece();
    }

    /**
     * Retourne le message d'erreur du formulaire des pièces.
     *
     * @return le message, ou une chaîne vide
     */
    public String getErreurPiece() {
        return erreurPiece.isVisible() ? erreurPiece.getText() : "";
    }

    /**
     * Retourne le message affiché en haut de l'écran.
     *
     * @return le message, ou une chaîne vide
     */
    public String getMessage() {
        return message.isVisible() ? message.getText() : "";
    }
}
