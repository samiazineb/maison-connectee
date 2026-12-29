package ma.projet.maisonconnectee.ui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.NodeOrientation;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.i18n.Langue;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.persistance.ConvertisseurEtat;
import ma.projet.maisonconnectee.persistance.DepotEtat;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde;
import ma.projet.maisonconnectee.persistance.PersistanceException;
import ma.projet.maisonconnectee.regle.ReglesDemo;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.securite.ServiceUtilisateurs;
import ma.projet.maisonconnectee.securite.Utilisateur;
import ma.projet.maisonconnectee.ui.composant.Notificateur;

/**
 * La fenêtre de l'application et son cycle de vie (phase 11).
 *
 * <ul>
 *   <li><b>Au démarrage</b>, elle relit la sauvegarde (T11.1) ; s'il n'y en a pas, ou si elle est
 *       illisible, elle part de la maison de démonstration.</li>
 *   <li><b>Pendant l'utilisation</b>, elle sauvegarde toutes les quelques minutes, et reconstruit
 *       les écrans quand on change de langue (T11.2) : textes traduits et, en arabe, interface
 *       retournée de droite à gauche.</li>
 *   <li><b>À la fermeture</b>, elle sauvegarde une dernière fois et arrête l'horloge.</li>
 * </ul>
 */
public class FenetrePrincipale {

    private static final Logger log = LoggerFactory.getLogger(FenetrePrincipale.class);

    /** Chemin du fichier FXML de la fenêtre principale. */
    public static final String FXML = "/ma/projet/maisonconnectee/ui/principale.fxml";

    private final DepotEtat depot;
    private final String feuilleDeStyle;
    private final ServiceUtilisateurs comptes;
    private final Utilisateur utilisateur;
    private final Runnable surDeconnexion;
    private Scene scene;
    private ContexteApplication contexte;
    private ControleurPrincipal principal;
    private Timeline sauvegardeAuto;
    private final List<String> messagesDemarrage = new ArrayList<>();
    private final ChangeListener<Langue> surLangue = (obs, ancienne, nouvelle) ->
            Platform.runLater(() -> reconstruire(Vue.REGLAGES));

    /**
     * Crée la fenêtre (sans l'afficher).
     *
     * @param depot          où sauvegarder l'état
     * @param feuilleDeStyle la feuille de style CSS de l'application
     */
    public FenetrePrincipale(DepotEtat depot, String feuilleDeStyle) {
        this(depot, feuilleDeStyle, null, null, () -> { });
    }

    /**
     * Crée la fenêtre d'un compte connecté (sans l'afficher).
     *
     * @param depot          où sauvegarder l'état
     * @param feuilleDeStyle la feuille de style CSS de l'application
     * @param comptes        la gestion des comptes (écran Administration), ou {@code null}
     * @param utilisateur    le compte connecté, qui donne les droits
     * @param surDeconnexion appelé quand l'utilisateur se déconnecte
     */
    public FenetrePrincipale(DepotEtat depot, String feuilleDeStyle, ServiceUtilisateurs comptes,
                             Utilisateur utilisateur, Runnable surDeconnexion) {
        this.depot = Objects.requireNonNull(depot, "Le dépôt est obligatoire");
        this.feuilleDeStyle = Objects.requireNonNull(feuilleDeStyle);
        this.comptes = comptes;
        this.utilisateur = utilisateur;
        this.surDeconnexion = Objects.requireNonNull(surDeconnexion);
    }

    /**
     * Charge l'état, construit l'interface et affiche la fenêtre.
     *
     * @param fenetre la fenêtre fournie par JavaFX
     */
    public void ouvrir(Stage fenetre) {
        brancher(chargerOuDemonstration());
        Parent racine = construireRacine();
        scene = new Scene(racine, 1200, 760);
        scene.getStylesheets().add(feuilleDeStyle);
        contexte.getTheme().attacher(scene);
        appliquerSens();

        sauvegardeAuto = new Timeline(new KeyFrame(Duration.minutes(Configuration.intervalleSauvegarde()),
                e -> sauvegarderEnSilence()));
        sauvegardeAuto.setCycleCount(Timeline.INDEFINITE);
        sauvegardeAuto.play();

        fenetre.setTitle(Messages.t("app.titre"));
        fenetre.setMinWidth(980);
        fenetre.setMinHeight(640);
        fenetre.setScene(scene);
        fenetre.show();
        annoncerDemarrage();
    }

    /** Sauvegarde une dernière fois puis arrête la simulation. Appelée à la fermeture. */
    public void fermer() {
        if (sauvegardeAuto != null) {
            sauvegardeAuto.stop();
        }
        if (contexte != null) {
            contexte.getHorloge().pause();
            contexte.getSauvegarde().ifPresent(ServiceSauvegarde::sauvegarderSansErreur);
            contexte.arreter();
        }
    }

    /** @return le contexte actuel (il change si l'on repart de la maison de démonstration) */
    public ContexteApplication getContexte() {
        return contexte;
    }

    /** @return le contrôleur de la fenêtre principale actuelle */
    public ControleurPrincipal getPrincipal() {
        return principal;
    }

    // ----- Démarrage -----

    private ContexteApplication chargerOuDemonstration() {
        int vitesse = Configuration.vitesseSimulation();
        // Langue du premier lancement ; une sauvegarde rechargée la remplace par celle choisie.
        Messages.utiliser(Langue.depuis(Configuration.langue()));
        try {
            Optional<EtatSauvegarde> etat = depot.charger();
            if (etat.isPresent()) {
                ConvertisseurEtat.Restauration restauration = ConvertisseurEtat.restaurer(etat.get());
                ContexteApplication restaure = ContexteApplication.restaurer(restauration, vitesse);
                messagesDemarrage.add(Messages.t("sauvegarde.rechargee",
                        restaure.getMaison().getAppareils().size(), restaure.getScenarios().getScenarios().size(),
                        restaure.getRegles().getRegles().size()));
                if (!restauration.avertissements().isEmpty()) {
                    messagesDemarrage.add(Messages.t("sauvegarde.avertissements", restauration.avertissements().size()));
                }
                log.info("Maison rechargée depuis la sauvegarde ({} avertissement(s))",
                        restauration.avertissements().size());
                return restaure;
            }
        } catch (PersistanceException e) {
            log.error("Sauvegarde inutilisable : départ de la maison de démonstration", e);
            messagesDemarrage.add("✗" + Messages.t("sauvegarde.illisible", e.getMessage()));
        }
        return demonstration(LocalDateTime.of(LocalDate.now(), LocalTime.of(7, 0)), vitesse);
    }

    /**
     * Crée un contexte avec la maison de démonstration, ses scénarios et ses règles.
     *
     * @param debut   l'heure simulée de départ
     * @param vitesse la vitesse de la simulation
     * @return le contexte
     */
    public static ContexteApplication demonstration(LocalDateTime debut, int vitesse) {
        Maison maison = MaisonDemo.creer();
        ContexteApplication demo = new ContexteApplication(maison, debut, vitesse);
        ScenariosDemo.creer(maison).forEach(demo.getScenarios()::ajouter);
        ReglesDemo.creer(maison).forEach(demo.getRegles()::ajouter);
        return demo;
    }

    // Relie un contexte à la fenêtre : sauvegarde et écoute de la langue.
    private void brancher(ContexteApplication nouveau) {
        if (contexte != null) {
            contexte.getLangue().langueProperty().removeListener(surLangue);
        }
        contexte = nouveau;
        contexte.setSauvegarde(new ServiceSauvegarde(depot, contexte, () -> Platform.runLater(this::recommencer)));
        // Session : le compte connecté, la gestion des comptes, et ce que font l'administration
        // (sauvegarder puis reconstruire les écrans) et la déconnexion.
        contexte.setUtilisateur(utilisateur);
        contexte.setComptes(comptes);
        contexte.setSurStructureModifiee(this::apresAdministration);
        contexte.setSurDeconnexion(surDeconnexion);
        contexte.getLangue().langueProperty().addListener(surLangue);
    }

    private Parent construireRacine() {
        Parent racine = ChargeurVue.charger(FXML, contexte);
        principal = (ControleurPrincipal) ChargeurVue.controleurDe(racine);
        return racine;
    }

    // ----- Changement de langue -----

    /**
     * Reconstruit tous les écrans, par exemple dans une nouvelle langue. La maison, la
     * simulation et l'assistant ne sont pas touchés : seul l'affichage est refait.
     *
     * @param vue l'écran à afficher ensuite
     */
    public void reconstruire(Vue vue) {
        // Les anciens écrans arrêtent d'écouter le bus avant d'être remplacés.
        contexte.getBusEcrans().toutResilier();
        Parent racine = construireRacine();
        scene.setRoot(racine);
        contexte.getTheme().attacher(scene);
        appliquerSens();
        if (scene.getWindow() instanceof Stage fenetre) {
            fenetre.setTitle(Messages.t("app.titre"));
        }
        principal.afficher(vue);
    }

    // L'arabe s'écrit de droite à gauche : JavaFX retourne alors toute l'interface en miroir.
    private void appliquerSens() {
        scene.setNodeOrientation(Messages.langue().estDeDroiteAGauche()
                ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
    }

    // Après un ajout, une modification ou une suppression de pièce ou d'appareil : on
    // sauvegarde tout de suite, puis on reconstruit les écrans (ils affichent la nouvelle maison).
    private void apresAdministration(String message) {
        sauvegarderEnSilence();
        Vue courante = principal.getVueAffichee();
        reconstruire(courante == null ? Vue.TABLEAU_DE_BORD : courante);
        principal.getNotificateur().afficher(Notificateur.Genre.SUCCES, Messages.t("admin.titreNotification"),
                message, null);
    }

    // ----- Sauvegarde -----

    private void sauvegarderEnSilence() {
        contexte.getSauvegarde().map(ServiceSauvegarde::sauvegarderSansErreur).ifPresent(erreur ->
                principal.getNotificateur().afficher(Notificateur.Genre.ERREUR,
                        Messages.t("sauvegarde.echec"), erreur, Vue.REGLAGES));
    }

    // Repart de la maison de démonstration (la sauvegarde vient d'être effacée).
    private void recommencer() {
        ContexteApplication ancien = contexte;
        ancien.getBusEcrans().toutResilier();
        ancien.arreter();
        ContexteApplication demo = demonstration(ancien.getHorloge().maintenant(), ancien.getHorloge().getVitesse());
        demo.getTheme().setTheme(ancien.getTheme().getTheme());
        demo.getLangue().setLangue(ancien.getLangue().getLangue());
        brancher(demo);
        scene.setRoot(construireRacine());
        contexte.getTheme().attacher(scene);
        appliquerSens();
        principal.afficher(Vue.TABLEAU_DE_BORD);
        principal.getNotificateur().afficher(Notificateur.Genre.SUCCES, Messages.t("sauvegarde.recommence"),
                Messages.t("sauvegarde.recommence.message"), null);
    }

    private void annoncerDemarrage() {
        for (String message : messagesDemarrage) {
            boolean erreur = message.startsWith("✗");
            principal.getNotificateur().afficher(erreur ? Notificateur.Genre.ERREUR : Notificateur.Genre.INFO,
                    Messages.t(erreur ? "sauvegarde.titre.erreur" : "sauvegarde.titre"),
                    erreur ? message.substring(1) : message, erreur ? Vue.REGLAGES : null);
        }
        messagesDemarrage.clear();
    }
}
