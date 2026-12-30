package ma.projet.maisonconnectee;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.persistance.DepotBaseDeDonnees;
import ma.projet.maisonconnectee.persistance.DepotEtat;
import ma.projet.maisonconnectee.persistance.DepotJson;
import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.i18n.Langue;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.persistance.PersistanceException;
import ma.projet.maisonconnectee.securite.ServiceUtilisateurs;
import ma.projet.maisonconnectee.securite.Utilisateur;
import ma.projet.maisonconnectee.ui.ChargeurVue;
import ma.projet.maisonconnectee.ui.ControleurConnexion;
import ma.projet.maisonconnectee.ui.FenetrePrincipale;
import ma.projet.maisonconnectee.ui.GestionnaireTheme;
import ma.projet.maisonconnectee.ui.TailleFenetre;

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

    /** Écran de connexion, affiché avant la fenêtre principale. */
    public static final String FXML_CONNEXION = "/ma/projet/maisonconnectee/ui/connexion.fxml";

    private FenetrePrincipale fenetrePrincipale;
    private DepotEtat depot;
    private BaseDeDonnees base;
    private ServiceUtilisateurs comptes;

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

        // La maison est enregistrée dans une base de données (H2 intégrée, ou MySQL), ou dans un
        // fichier JSON si sauvegarde.type=json. Les comptes sont toujours dans la base.
        base = BaseDeDonnees.depuisConfiguration();
        depot = "json".equals(Configuration.typeSauvegarde())
                ? new DepotJson(Configuration.fichierSauvegarde())
                : new DepotBaseDeDonnees(base);
        log.info("Sauvegarde : {}", depot.emplacement());
        comptes = new ServiceUtilisateurs(base);
        try {
            // Premier lancement : crée les rôles et les comptes de test (voir le README).
            comptes.initialiser();
        } catch (PersistanceException e) {
            // L'écran de connexion affichera l'erreur à la première tentative.
            log.error("Base de données injoignable : {}", e.getMessage());
        }

        Messages.utiliser(Langue.depuis(langue));
        fenetre.setTitle(Messages.t("app.titre"));
        TailleFenetre.preparer(fenetre);
        afficherConnexion(fenetre);
        fenetre.show();
        log.info("Écran de connexion affiché.");
    }

    // Authentification : on ne peut pas entrer dans l'application sans un compte valide.
    private void afficherConnexion(Stage fenetre) {
        Parent racine = ChargeurVue.charger(FXML_CONNEXION, null);
        ControleurConnexion controleur = (ControleurConnexion) ChargeurVue.controleurDe(racine);
        controleur.preparer(comptes, base.description(), utilisateur -> ouvrirApplication(fenetre, utilisateur));
        Scene scene = TailleFenetre.creerScene(fenetre, racine);
        scene.getStylesheets().add(MainApp.class.getResource(FEUILLE_DE_STYLE).toExternalForm());
        new GestionnaireTheme().attacher(scene);
        fenetre.setScene(scene);
    }

    // Fenêtre principale (T3.1). Phase 11 : elle relit la sauvegarde (maison, scénarios, règles,
    // historique, préférences) ou, au premier lancement, crée la maison de démonstration. Elle
    // sauvegarde ensuite toute seule, et se reconstruit quand on change de langue.
    private void ouvrirApplication(Stage fenetre, Utilisateur utilisateur) {
        fenetrePrincipale = new FenetrePrincipale(depot, MainApp.class.getResource(FEUILLE_DE_STYLE).toExternalForm(),
                comptes, utilisateur, () -> deconnecter(fenetre));
        fenetrePrincipale.ouvrir(fenetre);
        log.info("Fenêtre affichée pour « {} » ({}).", utilisateur.identifiant(), utilisateur.role());
    }

    // Déconnexion : on sauvegarde, on arrête la simulation, et on revient à la connexion.
    private void deconnecter(Stage fenetre) {
        if (fenetrePrincipale != null) {
            fenetrePrincipale.fermer();
            fenetrePrincipale = null;
        }
        log.info("Déconnexion.");
        fenetre.setTitle(Messages.t("app.titre"));
        afficherConnexion(fenetre);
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
