package ma.projet.maisonconnectee;

import javafx.application.Application;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.persistance.DepotBaseDeDonnees;
import ma.projet.maisonconnectee.persistance.DepotEtat;
import ma.projet.maisonconnectee.persistance.DepotJson;
import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.ui.FenetrePrincipale;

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

    private FenetrePrincipale fenetrePrincipale;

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

        // Fenêtre principale (T3.1). Phase 11 : elle relit la sauvegarde (maison, scénarios,
        // règles, historique, préférences) ou, au premier lancement, crée la maison de
        // démonstration (T1.7) avec ses scénarios (phase 5) et ses règles (phase 6). Elle
        // sauvegarde ensuite toute seule, et se reconstruit quand on change de langue.
        // Depuis la mise en conformité : la maison est enregistrée dans une base de données
        // (H2 intégrée, ou MySQL), ou dans un fichier JSON si sauvegarde.type=json.
        DepotEtat depot = "json".equals(Configuration.typeSauvegarde())
                ? new DepotJson(Configuration.fichierSauvegarde())
                : new DepotBaseDeDonnees(BaseDeDonnees.depuisConfiguration());
        log.info("Sauvegarde : {}", depot.emplacement());
        fenetrePrincipale = new FenetrePrincipale(depot,
                MainApp.class.getResource(FEUILLE_DE_STYLE).toExternalForm());
        fenetrePrincipale.ouvrir(fenetre);

        log.info("Fenêtre affichée avec succès.");
    }

    /** Appelée par JavaFX à la fermeture de la fenêtre : on sauvegarde puis on arrête l'horloge. */
    @Override
    public void stop() {
        if (fenetrePrincipale != null) {
            fenetrePrincipale.fermer();
        }
        log.info("Application fermée.");
    }
}
