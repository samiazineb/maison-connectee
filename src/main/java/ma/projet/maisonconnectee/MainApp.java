package ma.projet.maisonconnectee;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;

/**
 * Point de départ de l'interface JavaFX.
 * Cette classe hérite de {@link Application} : c'est JavaFX qui appelle
 * automatiquement la méthode start() pour créer et afficher la fenêtre.
 */
public class MainApp extends Application {

    // Le "logger" sert à afficher des messages de diagnostic (T0.3)
    private static final Logger log = LoggerFactory.getLogger(MainApp.class);

    @Override
    public void start(Stage fenetre) {
        log.info("Démarrage de l'application Maison Connectée...");

        // Lecture des réglages depuis application.properties (T0.4)
        double prixKwh = Configuration.prixKwh();
        int vitesse = Configuration.vitesseSimulation();
        String langue = Configuration.langue();
        log.info("Réglages chargés -> prix kWh = {} MAD | vitesse simulation = x{} | langue = {}",
                prixKwh, vitesse, langue);

        // Maison de démonstration pré-remplie d'appareils (T1.7)
        Maison maison = MaisonDemo.creer();
        log.info("Maison chargée -> {}", maison);

        // 1) Le titre
        Label titre = new Label("🏠 Maison Connectée");
        titre.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");

        // 2) Une ligne d'infos qui PROUVE que la config est bien lue
        Label infos = new Label("Prix du kWh : " + prixKwh + " MAD    |    Langue : " + langue);
        infos.setStyle("-fx-font-size: 14px; -fx-text-fill: #666;");

        // 3) On empile le tout verticalement, centré
        VBox racine = new VBox(12, titre, infos);
        racine.setAlignment(Pos.CENTER);

        // 4) La scène (contenu de la fenêtre) en 900 x 600 pixels
        Scene scene = new Scene(racine, 900, 600);

        // 5) On configure et on affiche la fenêtre
        fenetre.setTitle("Maison Connectée");
        fenetre.setScene(scene);
        fenetre.show();

        log.info("Fenêtre affichée avec succès.");
    }
}
