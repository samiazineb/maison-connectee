package ma.projet.maisonconnectee.ui;

import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.securite.Permission;
import ma.projet.maisonconnectee.regle.MoteurRegles;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.RegleBloqueeEvenement;
import ma.projet.maisonconnectee.regle.RegleDeclencheeEvenement;
import ma.projet.maisonconnectee.simulation.Abonnable;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import ma.projet.maisonconnectee.ui.composant.CarteRegle;
import ma.projet.maisonconnectee.ui.composant.CreateurRegle;

/**
 * Contrôleur de l'écran « Règles » (T6.4).
 *
 * <p>Il affiche une {@link CarteRegle} par règle, le formulaire {@link CreateurRegle} pour en créer
 * une, et un journal de l'activité récente. Il s'abonne aux événements du moteur de règles
 * ({@link RegleDeclencheeEvenement}, {@link RegleBloqueeEvenement}) : quand une règle agit toute
 * seule pendant la simulation, sa carte s'illumine et le journal le raconte.
 */
public class ControleurRegles implements EcranRafraichissable {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final int TAILLE_JOURNAL = 8;

    // Une ligne du journal : l'heure simulée, le texte, et sa classe CSS (déclenchée, attente, erreur).
    private record Entree(String heure, String texte, String style) {
    }

    private final ContexteApplication contexte;
    private final MoteurRegles moteur;
    private final Map<Regle, CarteRegle> cartes = new LinkedHashMap<>();
    private final Deque<Entree> entrees = new ArrayDeque<>();
    private CreateurRegle createur;

    @FXML
    private VBox listeRegles;
    @FXML
    private VBox zoneCreateur;
    @FXML
    private Button boutonNouvelle;
    @FXML
    private Label message;
    @FXML
    private Label resume;
    @FXML
    private VBox journal;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurRegles(ContexteApplication contexte) {
        this.contexte = contexte;
        this.moteur = contexte.getRegles();
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        createur = new CreateurRegle(contexte.getMaison(), contexte.getScenarios(), this::enregistrer,
                () -> afficherCreateur(false));
        zoneCreateur.getChildren().add(createur);
        afficherCreateur(false);
        boutonNouvelle.setOnAction(e -> afficherCreateur(!zoneCreateur.isVisible()));
        message.setManaged(false);
        message.setVisible(false);

        // Les règles agissent sur le fil de l'horloge : on revient sur le fil JavaFX pour afficher.
        Abonnable bus = contexte.getBusEcrans();
        bus.abonner(RegleDeclencheeEvenement.class, e -> Platform.runLater(() -> surDeclenchement(e)));
        bus.abonner(RegleBloqueeEvenement.class, e -> Platform.runLater(() -> surAttente(e)));
        // À chaque battement, les cartes relisent l'état des règles (une attente a pu se terminer).
        bus.abonner(TicTacEvenement.class, e -> Platform.runLater(this::mettreAJourCartes));
        afficherJournal();
        rafraichir();
    }

    /** Recrée les cartes (une règle a pu être ajoutée ou supprimée). */
    @Override
    public void rafraichir() {
        cartes.clear();
        listeRegles.getChildren().clear();
        List<Regle> regles = moteur.getRegles();
        if (regles.isEmpty()) {
            Label vide = new Label(Messages.t("regles.vide"));
            vide.getStyleClass().add("texte-secondaire");
            listeRegles.getChildren().add(vide);
        }
        for (Regle regle : regles) {
            // Contrôle d'accès : seul un compte qui peut supprimer voit le bouton « Supprimer ».
            CarteRegle carte = new CarteRegle(regle, contexte.peut(Permission.SUPPRIMER) ? this::supprimer : null);
            cartes.put(regle, carte);
            listeRegles.getChildren().add(carte);
        }
        mettreAJourResume();
    }

    private void mettreAJourCartes() {
        cartes.values().forEach(CarteRegle::mettreAJour);
        mettreAJourResume();
    }

    private void mettreAJourResume() {
        List<Regle> regles = moteur.getRegles();
        long actives = regles.stream().filter(Regle::isActive).count();
        int declenchements = regles.stream().mapToInt(Regle::getNombreDeclenchements).sum();
        resume.setText(Messages.t("regles.resume", regles.size(), actives, declenchements));
    }

    private void supprimer(Regle regle) {
        // Seconde barrière, côté traitement : le refus est vérifié même si le bouton était visible.
        contexte.verifier(Permission.SUPPRIMER);
        moteur.supprimer(regle);
        rafraichir();
    }

    // Appelé par le formulaire ; une IllegalArgumentException (nom déjà pris) y sera affichée.
    private void enregistrer(Regle regle) {
        contexte.verifier(Permission.CREER);
        moteur.ajouter(regle);
        afficherCreateur(false);
        rafraichir();
        afficherMessage("✓  " + Messages.t("regles.creee", Libelles.cite(regle.getNom()), Libelles.regle(regle)));
        // Elle agit tout de suite si sa condition est déjà vraie, même simulation en pause.
        moteur.evaluer(contexte.getHorloge().maintenant());
    }

    private void surDeclenchement(RegleDeclencheeEvenement evenement) {
        Regle regle = evenement.regle();
        CarteRegle carte = cartes.get(regle);
        if (carte != null) {
            carte.signalerDeclenchement(evenement);
        }
        String heure = evenement.instant().format(HEURE);
        if (evenement.reussie()) {
            ajouterAuJournal(new Entree(heure, "⚡ " + Libelles.cite(regle.getNom()) + " : " + Libelles.action(regle.getAction()),
                    "entree-declenchee"));
            afficherMessage("⚡  " + heure + " · " + Messages.t("regles.aAgi", Libelles.cite(regle.getNom()),
                    Libelles.action(regle.getAction())));
        } else {
            ajouterAuJournal(new Entree(heure, "⚠ " + Libelles.cite(regle.getNom()) + " : " + evenement.erreur(),
                    "entree-erreur"));
            afficherMessage("⚠  " + heure + " · " + Messages.t("regles.echec", Libelles.cite(regle.getNom()),
                    evenement.erreur()));
        }
        mettreAJourResume();
    }

    private void surAttente(RegleBloqueeEvenement evenement) {
        CarteRegle carte = cartes.get(evenement.regle());
        if (carte != null) {
            carte.mettreAJour();
        }
        ajouterAuJournal(new Entree(evenement.instant().format(HEURE),
                "⏳ " + Messages.t("regles.attend", Libelles.cite(evenement.regle().getNom()),
                Libelles.cite(evenement.appareil().getNom()), Libelles.cite(evenement.bloquante().getNom())), "entree-attente"));
    }

    private void ajouterAuJournal(Entree entree) {
        entrees.addFirst(entree);
        while (entrees.size() > TAILLE_JOURNAL) {
            entrees.removeLast();
        }
        afficherJournal();
    }

    // Les dernières entrées, de la plus récente à la plus ancienne.
    private void afficherJournal() {
        journal.getChildren().clear();
        if (entrees.isEmpty()) {
            Label vide = new Label(Messages.t("regles.journalVide"));
            vide.getStyleClass().add("texte-secondaire");
            vide.setWrapText(true);
            journal.getChildren().add(vide);
            return;
        }
        for (Entree entree : entrees) {
            Label heure = new Label(entree.heure());
            heure.getStyleClass().add("journal-heure");
            heure.setMinWidth(Label.USE_PREF_SIZE);
            Label texte = new Label(entree.texte());
            texte.getStyleClass().add("journal-texte");
            texte.setWrapText(true);
            HBox.setHgrow(texte, Priority.ALWAYS);
            HBox ligne = new HBox(10, heure, texte);
            ligne.setAlignment(Pos.TOP_LEFT);
            ligne.getStyleClass().addAll("entree-journal", entree.style());
            journal.getChildren().add(ligne);
        }
    }

    private void afficherCreateur(boolean visible) {
        if (visible) {
            createur.rafraichirCibles(); // un scénario a pu être créé entre-temps
        }
        zoneCreateur.setVisible(visible);
        zoneCreateur.setManaged(visible);
        boutonNouvelle.setText(visible ? Messages.t("commun.fermer") : Messages.t("regles.nouvelle"));
    }

    private void afficherMessage(String texte) {
        message.setText(texte);
        message.setManaged(true);
        message.setVisible(true);
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne la carte affichée pour une règle.
     *
     * @param regle la règle
     * @return sa carte, ou {@code null} si elle n'est pas affichée
     */
    public CarteRegle carteDe(Regle regle) {
        return cartes.get(regle);
    }

    /**
     * Retourne le formulaire de création.
     *
     * @return le créateur de règle
     */
    public CreateurRegle getCreateur() {
        return createur;
    }

    /** Clique sur « + Nouvelle règle ». */
    public void ouvrirCreateur() {
        afficherCreateur(true);
    }

    /**
     * Retourne le texte du bandeau de message.
     *
     * @return le message affiché
     */
    public String getMessage() {
        return message.getText();
    }

    /**
     * Retourne le nombre de lignes du journal d'activité.
     *
     * @return le nombre d'entrées affichées
     */
    public int getNombreEntreesJournal() {
        return entrees.size();
    }

    /**
     * Retourne le résumé affiché sous le titre.
     *
     * @return par exemple {@code "5 règle(s) · 5 active(s) · 0 déclenchement(s) depuis le démarrage"}
     */
    public String getResume() {
        return resume.getText();
    }
}
