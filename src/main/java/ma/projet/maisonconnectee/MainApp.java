package ma.projet.maisonconnectee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.regle.ReglesDemo;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.ui.ChargeurVue;
import ma.projet.maisonconnectee.ui.ContexteApplication;

/**
 * Point de départ de l'interface JavaFX.
 * Cette classe hérite de {@link Application} : c'est JavaFX qui appelle
 * automatiquement la méthode start() pour créer et afficher la fenêtre.
 */
public class MainApp extends Application {

    // Le "logger" sert à afficher des messages de diagnostic (T0.3)
    private static final Logger log = LoggerFactory.getLogger(MainApp.class);

    /** Feuille de style de l'application (T3.1), dans src/main/resources. */
    public static final String FEUILLE_DE_STYLE = "/ma/projet/maisonconnectee/ui/style.css";

    private ContexteApplication contexte;

    @Override
    public void start(Stage fenetre) {
        log.info("Démarrage de l'application Maison Connectée...");

        // Assistant IA (T9.3) : sous Windows, Java vérifie les certificats HTTPS avec ceux de
        // Windows. Sinon, un antivirus ou un réseau qui inspecte HTTPS empêche de joindre Claude.
        if (System.getProperty("os.name", "").startsWith("Windows")
                && System.getProperty("javax.net.ssl.trustStoreType") == null) {
            System.setProperty("javax.net.ssl.trustStoreType", "Windows-ROOT");
        }

        // Lecture des réglages depuis application.properties (T0.4)
        double prixKwh = Configuration.prixKwh();
        int vitesse = Configuration.vitesseSimulation();
        String langue = Configuration.langue();
        log.info("Réglages chargés -> prix kWh = {} MAD | vitesse simulation = x{} | langue = {}",
                prixKwh, vitesse, langue);

        // Maison de démonstration pré-remplie d'appareils (T1.7)
        Maison maison = MaisonDemo.creer();
        log.info("Maison chargée -> {}", maison);

        // Contexte partagé par tous les écrans : maison + simulation (T3.1).
        // La simulation démarre aujourd'hui à 7 h, à l'arrêt (bouton ▶ en T3.4).
        contexte = new ContexteApplication(maison, LocalDateTime.of(LocalDate.now(), LocalTime.of(7, 0)), vitesse);
        // Scénarios d'exemple : Bonjour (7 h), Bonne nuit (23 h), Départ, Soirée cinéma (phase 5)
        ScenariosDemo.creer(maison).forEach(contexte.getScenarios()::ajouter);
        // Règles d'exemple : lumière de nuit, extinction du couloir, alerte fumée, clim (phase 6)
        ReglesDemo.creer(maison).forEach(contexte.getRegles()::ajouter);

        // Fenêtre principale : barre latérale + écrans (T3.1)
        Parent racine = ChargeurVue.charger("/ma/projet/maisonconnectee/ui/principale.fxml", contexte);
        Scene scene = new Scene(racine, 1200, 760);
        scene.getStylesheets().add(MainApp.class.getResource(FEUILLE_DE_STYLE).toExternalForm());
        // Thème AtlantaFX + palette claire / sombre (T3.5)
        contexte.getTheme().attacher(scene);

        fenetre.setTitle("Maison Connectée");
        fenetre.setMinWidth(980);
        fenetre.setMinHeight(640);
        fenetre.setScene(scene);
        fenetre.show();

        log.info("Fenêtre affichée avec succès.");
    }

    /** Appelée par JavaFX à la fermeture de la fenêtre : on arrête proprement l'horloge. */
    @Override
    public void stop() {
        if (contexte != null) {
            contexte.arreter();
        }
        log.info("Application fermée.");
    }
}
