package ma.projet.maisonconnectee.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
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

    private ContexteApplication contexte;
    private Maison maison;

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
        Parent racine = ChargeurVue.charger("/ma/projet/maisonconnectee/ui/principale.fxml", contexte);
        Scene scene = new Scene(racine, 1200, 760);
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
}
