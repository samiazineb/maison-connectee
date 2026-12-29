package ma.projet.maisonconnectee.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import ma.projet.maisonconnectee.MainApp;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.securite.Role;
import ma.projet.maisonconnectee.securite.ServiceUtilisateurs;
import ma.projet.maisonconnectee.securite.Utilisateur;
import ma.projet.maisonconnectee.service.FiltreAppareils;
import ma.projet.maisonconnectee.ui.composant.CarteAppareil;
import ma.projet.maisonconnectee.ui.composant.CarteScenario;
import ma.projet.maisonconnectee.ui.composant.Interrupteur;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.framework.junit5.Stop;
import org.testfx.util.WaitForAsyncUtils;

/**
 * T10.2 : tests d'interface avec TestFX. Un « robot » clique dans la vraie fenêtre comme le
 * ferait un utilisateur, puis on vérifie l'effet sur le modèle (la maison).
 *
 * <p>Par défaut, la fenêtre est affichée dans un écran virtuel (Monocle) : aucun écran n'est
 * nécessaire, ce qui permet de lancer ces tests en intégration continue. Pour voir le robot
 * travailler : {@code mvnw test -Dtest=InterfaceTest -Dtestfx.headless=false}.
 */
@ExtendWith(ApplicationExtension.class)
class InterfaceTest {

    private static final Utilisateur ADMIN = new Utilisateur(1, "admin", "Administrateur", Role.ADMINISTRATEUR,
            true, null);
    private static final Utilisateur HABITANT = new Utilisateur(2, "habitant", "Habitant", Role.HABITANT, true, null);

    private ContexteApplication contexte;
    private Maison maison;
    private Scene scene;

    /** Prépare l'écran virtuel avant que JavaFX ne démarre. */
    @BeforeAll
    static void ecranVirtuel() {
        if (Boolean.parseBoolean(System.getProperty("testfx.headless", "true"))) {
            System.setProperty("testfx.robot", "glass");
            System.setProperty("testfx.headless", "true");
            System.setProperty("glass.platform", "Monocle");
            System.setProperty("monocle.platform", "Headless");
            System.setProperty("prism.order", "sw");
            System.setProperty("prism.text", "t2k");
            System.setProperty("java.awt.headless", "true");
        }
    }

    /** Ouvre la fenêtre de l'application, comme {@link MainApp}, l'horloge à l'arrêt. */
    @Start
    void demarrer(Stage fenetre) {
        maison = MaisonDemo.creer();
        contexte = new ContexteApplication(maison, LocalDateTime.of(2026, 12, 7, 20, 0), 60);
        ScenariosDemo.creer(maison).forEach(contexte.getScenarios()::ajouter);
        // Comme après l'écran de connexion : un administrateur est connecté.
        contexte.setUtilisateur(ADMIN);
        Parent racine = ChargeurVue.charger("/ma/projet/maisonconnectee/ui/principale.fxml", contexte);
        scene = new Scene(racine, 1200, 760);
        scene.getStylesheets().add(MainApp.class.getResource(MainApp.FEUILLE_DE_STYLE).toExternalForm());
        contexte.getTheme().attacher(scene);
        fenetre.setScene(scene);
        fenetre.show();
    }

    @Stop
    void arreter() {
        contexte.arreter();
    }

    private <T extends Appareil> T appareil(String nom, Class<T> type) {
        return maison.getAppareils().stream().filter(a -> a.getNom().equals(nom))
                .map(type::cast).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Allumer une lampe depuis l'écran « Pièces & Appareils »")
    void allumerUneLampe(FxRobot robot) {
        Lampe lampe = appareil("Lampe de l'entrée", Lampe.class);
        assertFalse(lampe.estAllume());

        robot.clickOn(Vue.PIECES.getLibelle());
        assertEquals(Vue.PIECES.getLibelle(), robot.lookup(".titre-vue").queryAs(Label.class).getText());

        CarteAppareil carte = robot.lookup(".carte-appareil")
                .match((CarteAppareil c) -> c.lookup(".nom-appareil") instanceof Label l
                        && l.getText().equals(lampe.getNom()))
                .queryAs(CarteAppareil.class);
        Node interrupteur = carte.lookup(".interrupteur");
        robot.clickOn(interrupteur);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lampe.estAllume(), "le clic sur l'interrupteur allume la lampe");
        assertTrue(((Interrupteur) interrupteur).selectionneProperty().get());

        robot.clickOn(interrupteur);
        WaitForAsyncUtils.waitForFxEvents();
        assertFalse(lampe.estAllume(), "un second clic l'éteint");
    }

    @Test
    @DisplayName("Lancer le scénario « Bonne nuit » depuis l'écran « Scénarios »")
    void lancerUnScenario(FxRobot robot) {
        robot.interact(() -> {
            maison.getAppareils(Lampe.class).forEach(Lampe::allumer);
            maison.getAppareils(Volet.class).forEach(Volet::ouvrir);
        });

        robot.clickOn(Vue.SCENARIOS.getLibelle());
        CarteScenario carte = robot.lookup(".carte-scenario")
                .match((CarteScenario c) -> c.getScenario().getNom().equals("Bonne nuit"))
                .queryAs(CarteScenario.class);
        robot.clickOn(carte.getBoutonActiver());
        WaitForAsyncUtils.waitForFxEvents();

        assertTrue(maison.getAppareils(Lampe.class).stream().noneMatch(Lampe::estAllume), "lampes éteintes");
        assertTrue(maison.getAppareils(Volet.class).stream().allMatch(Volet::estFerme), "volets fermés");
        assertTrue(appareil("Porte d'entrée", Serrure.class).estVerrouillee(), "porte verrouillée");
        assertFalse(carte.getTexteDerniereExecution().isBlank(), "la carte affiche la dernière exécution");
    }

    // ----- Mise en conformité : connexion, rôles, administration, recherche -----

    // Reconstruit la fenêtre pour un autre compte connecté.
    private ControleurPrincipal reconnecter(FxRobot robot, Utilisateur utilisateur) {
        robot.interact(() -> {
            contexte.getBusEcrans().toutResilier();
            contexte.setUtilisateur(utilisateur);
            scene.setRoot(ChargeurVue.charger("/ma/projet/maisonconnectee/ui/principale.fxml", contexte));
        });
        return (ControleurPrincipal) ChargeurVue.controleurDe(scene.getRoot());
    }

    @Test
    @DisplayName("Écran de connexion : refuse un mauvais mot de passe, accepte un compte valide")
    void ecranDeConnexion(FxRobot robot) {
        ServiceUtilisateurs comptes = new ServiceUtilisateurs(BaseDeDonnees.enMemoire("interface_connexion"));
        comptes.initialiser();
        Utilisateur[] connecte = new Utilisateur[1];
        ControleurConnexion[] controleur = new ControleurConnexion[1];
        robot.interact(() -> {
            Parent racine = ChargeurVue.charger(MainApp.FXML_CONNEXION, null);
            controleur[0] = (ControleurConnexion) ChargeurVue.controleurDe(racine);
            controleur[0].preparer(comptes, "H2 — test", u -> connecte[0] = u);
            scene.setRoot(racine);
        });

        robot.interact(() -> controleur[0].connecter("admin", "mauvais"));
        assertEquals(null, connecte[0], "pas d'entrée sans compte valide");
        assertFalse(controleur[0].getErreur().isBlank(), "la raison du refus est affichée");

        robot.interact(() -> {
            robot.lookup("#champIdentifiant").queryAs(javafx.scene.control.TextField.class).setText("habitant");
            robot.lookup("#champMotDePasse").queryAs(javafx.scene.control.TextField.class)
                    .setText(ServiceUtilisateurs.HABITANT_MOT_DE_PASSE);
        });
        robot.clickOn("#boutonConnexion");
        WaitForAsyncUtils.waitForFxEvents();
        assertNotNull(connecte[0], controleur[0].getErreur());
        assertEquals(Role.HABITANT, connecte[0].role());
    }

    @Test
    @DisplayName("Contrôle d'accès : l'habitant ne voit ni l'Administration ni les boutons Supprimer")
    void habitantSansAdministration(FxRobot robot) {
        ControleurPrincipal principal = reconnecter(robot, HABITANT);
        assertFalse(principal.proposeEcran(Vue.ADMINISTRATION));
        assertTrue(robot.lookup(Vue.ADMINISTRATION.getLibelle()).queryAll().isEmpty(), "pas de bouton dans le menu");
        robot.interact(() -> principal.afficher(Vue.ADMINISTRATION));
        assertTrue(principal.getVueAffichee() != Vue.ADMINISTRATION, "l'écran reste fermé");

        robot.clickOn(Vue.SCENARIOS.getLibelle());
        assertTrue(robot.lookup(".carte-scenario .bouton-supprimer").queryAll().isEmpty());
        assertFalse(robot.lookup(".carte-scenario .bouton-modifier").queryAll().isEmpty(),
                "l'habitant peut modifier un scénario");

        ControleurPrincipal admin = reconnecter(robot, ADMIN);
        assertTrue(admin.proposeEcran(Vue.ADMINISTRATION));
        robot.clickOn(Vue.SCENARIOS.getLibelle());
        assertFalse(robot.lookup(".carte-scenario .bouton-supprimer").queryAll().isEmpty());
    }

    @Test
    @DisplayName("Recherche : la liste des appareils se filtre pendant la saisie")
    void rechercheAppareils(FxRobot robot) {
        robot.clickOn(Vue.PIECES.getLibelle());
        ControleurPieces pieces = (ControleurPieces) ChargeurVue.controleurDe(
                (Parent) robot.lookup(".defilement").match(n -> ChargeurVue.controleurDe((Parent) n)
                        instanceof ControleurPieces).query());
        Appareil camera = appareil("Caméra de l'entrée", Appareil.class);
        Appareil lampe = appareil("Lampe de l'entrée", Lampe.class);

        robot.clickOn(pieces.getChampRecherche()).write("camera");
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(pieces.estAffiche(camera));
        assertFalse(pieces.estAffiche(lampe));

        robot.interact(() -> {
            pieces.getChampRecherche().setText("entree");
            pieces.getFiltreEtat().setValue(FiltreAppareils.Etat.ALLUMES);
        });
        assertFalse(pieces.estAffiche(lampe), "filtres combinés : la lampe de l'entrée est éteinte");
        robot.interact(() -> ((Lampe) lampe).allumer());
        robot.interact(pieces::rafraichir);
        assertTrue(pieces.estAffiche(lampe));
    }

    @Test
    @DisplayName("Administration : créer une pièce ; une pièce non vide n'est pas supprimée")
    void administrationPieces(FxRobot robot) {
        robot.clickOn(Vue.ADMINISTRATION.getLibelle());
        ControleurAdministration admin = (ControleurAdministration) ChargeurVue.controleurDe(
                (Parent) robot.lookup(".onglets-admin").query().getParent());
        admin.setConfirmation(question -> true);
        int avant = maison.getPieces().size();

        robot.interact(() -> admin.creerPiece("Buanderie"));
        assertEquals(avant + 1, maison.getPieces().size());
        assertTrue(admin.getMessage().contains("Buanderie"));

        robot.interact(() -> admin.creerPiece("Salon"));
        assertTrue(admin.getErreurPiece().contains("Salon"), "nom déjà pris : l'erreur est expliquée");

        robot.interact(() -> admin.supprimerPiece(maison.trouverPiece("Bureau").orElseThrow()));
        assertFalse(admin.getErreurPiece().isBlank(), "pièce non vide : refus expliqué");
        assertTrue(maison.trouverPiece("Bureau").isPresent());

        robot.interact(() -> admin.supprimerPiece(maison.trouverPiece("Buanderie").orElseThrow()));
        assertEquals(avant, maison.getPieces().size());
        assertTrue(admin.getTableComptes().getItems().isEmpty(), "sans base de données, aucun compte n'est listé");
    }

    @Test
    @DisplayName("Modifier un scénario : le formulaire s'ouvre prérempli, le scénario est renommé")
    void modifierUnScenario(FxRobot robot) {
        robot.clickOn(Vue.SCENARIOS.getLibelle());
        CarteScenario carte = robot.lookup(".carte-scenario")
                .match((CarteScenario c) -> c.getScenario().getNom().equals("Bonne nuit"))
                .queryAs(CarteScenario.class);
        int actions = carte.getScenario().getActions().size();
        robot.clickOn(carte.lookup(".bouton-modifier"));
        WaitForAsyncUtils.waitForFxEvents();

        ControleurScenarios ecran = (ControleurScenarios) ChargeurVue.controleurDe(
                (Parent) robot.lookup(".defilement").match(n -> ChargeurVue.controleurDe((Parent) n)
                        instanceof ControleurScenarios).query());
        assertEquals("Bonne nuit", ecran.getCreateur().getChampNom().getText(), "prérempli");
        assertEquals(actions, ecran.getCreateur().getNombreActions());

        robot.interact(() -> {
            ecran.getCreateur().getChampNom().setText("Dodo");
            ecran.getCreateur().cliquerEnregistrer();
        });
        assertTrue(contexte.getScenarios().trouver("Dodo").isPresent());
        assertTrue(contexte.getScenarios().trouver("Bonne nuit").isEmpty());
        assertEquals(actions, contexte.getScenarios().trouver("Dodo").orElseThrow().getActions().size());
    }
}
