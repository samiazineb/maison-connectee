package ma.projet.maisonconnectee.ui;

import java.util.EnumMap;
import java.util.Map;

import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.securite.Permission;
import ma.projet.maisonconnectee.securite.Utilisateur;
import ma.projet.maisonconnectee.ui.composant.ControleTemps;
import ma.projet.maisonconnectee.ui.composant.Notificateur;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Contrôleur de la fenêtre principale : barre latérale + zone de contenu (T3.1).
 *
 * <p>Les boutons de la barre latérale sont créés à partir de l'enum {@link Vue}. Cliquer sur
 * un bouton affiche l'écran correspondant au centre. Chaque écran n'est chargé qu'<b>une
 * fois</b>, la première fois qu'on l'ouvre, puis il est gardé en mémoire : revenir sur un
 * écran est instantané et il garde son état.
 */
public class ControleurPrincipal {

    private static final Logger log = LoggerFactory.getLogger(ControleurPrincipal.class);

    private final ContexteApplication contexte;
    private final Map<Vue, Parent> ecransCharges = new EnumMap<>(Vue.class);
    private final Map<Vue, ToggleButton> boutons = new EnumMap<>(Vue.class);
    private final ToggleGroup groupe = new ToggleGroup();

    @FXML
    private VBox menu;
    @FXML
    private StackPane contenu;
    @FXML
    private Label titreVue;
    @FXML
    private Label sousTitreVue;
    @FXML
    private Label nomMaison;
    @FXML
    private HBox zoneDroite;
    @FXML
    private VBox notifications;

    @FXML
    private VBox zoneCompte;

    private ControleTemps controleTemps;
    private Notificateur notificateur;
    private Vue vueAffichee;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurPrincipal(ContexteApplication contexte) {
        this.contexte = contexte;
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        for (Vue vue : Vue.values()) {
            // Contrôle d'accès : l'écran « Administration » n'existe que pour l'administrateur.
            if (vue == Vue.ADMINISTRATION && !contexte.peut(Permission.ADMINISTRER)) {
                continue;
            }
            ToggleButton bouton = new ToggleButton(vue.getLibelle());
            bouton.getStyleClass().add("bouton-menu");
            bouton.setMaxWidth(Double.MAX_VALUE);
            bouton.setToggleGroup(groupe);
            bouton.setOnAction(e -> afficher(vue));
            boutons.put(vue, bouton);
            menu.getChildren().add(bouton);
        }
        // Un bouton de menu reste toujours sélectionné : cliquer sur le bouton actif ne le
        // désélectionne pas.
        groupe.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null && ancien != null) {
                ancien.setSelected(true);
            }
        });
        nomMaison.setText(contexte.getMaison().getNom());
        afficherCompte();

        // Barre du haut : contrôle du temps (T3.4) + bascule clair / sombre (T3.5).
        controleTemps = new ControleTemps(contexte.getHorloge(), contexte.getBusEcrans());
        Button boutonTheme = new Button();
        boutonTheme.getStyleClass().addAll("bouton-temps", "bouton-theme");
        boutonTheme.setOnAction(e -> contexte.getTheme().basculer());
        boutonTheme.textProperty().bind(Bindings.createStringBinding(
                () -> contexte.getTheme().getTheme() == Theme.SOMBRE ? "☀" : "☾",
                contexte.getTheme().themeProperty()));
        boutonTheme.setTooltip(new Tooltip(Messages.t("theme.basculer")));
        zoneDroite.getChildren().addAll(controleTemps, boutonTheme);

        // Notifications en bas de la fenêtre (T11.3) ; un clic ouvre l'écran concerné.
        notificateur = new Notificateur(notifications, contexte.getBusEcrans(), this::afficher);

        afficher(Vue.TABLEAU_DE_BORD);
    }

    /**
     * Affiche un écran au centre de la fenêtre et sélectionne son bouton dans le menu.
     *
     * @param vue l'écran à afficher
     */
    public void afficher(Vue vue) {
        if (!boutons.containsKey(vue)) {
            // Écran interdit pour ce compte (Administration pour un habitant) : on n'y va pas.
            log.warn("Écran {} refusé au compte connecté", vue);
            return;
        }
        vueAffichee = vue;
        Parent ecran = ecransCharges.computeIfAbsent(vue,
                v -> ChargeurVue.charger(v.getCheminFxml(), contexte));
        contenu.getChildren().setAll(ecran);
        // L'écran se remet à jour s'il le sait (polymorphisme via l'interface EcranRafraichissable).
        if (ChargeurVue.controleurDe(ecran) instanceof EcranRafraichissable rafraichissable) {
            rafraichissable.rafraichir();
        }
        titreVue.setText(vue.getLibelle());
        sousTitreVue.setText(vue.getSousTitre());
        boutons.get(vue).setSelected(true);
        log.debug("Écran affiché : {}", vue.getLibelle());
    }

    // Bas de la barre latérale : le compte connecté, son rôle et le bouton « Se déconnecter ».
    private void afficherCompte() {
        Utilisateur utilisateur = contexte.getUtilisateur();
        if (utilisateur == null) {
            zoneCompte.setVisible(false);
            zoneCompte.setManaged(false);
            return;
        }
        Label nom = new Label("👤  " + utilisateur.nomComplet());
        nom.getStyleClass().add("nom-compte");
        Label role = new Label(Messages.t("role." + utilisateur.role().name()));
        role.getStyleClass().add("role-compte");
        Button deconnexion = new Button(Messages.t("compte.deconnexion"));
        deconnexion.getStyleClass().add("bouton-lien");
        deconnexion.setOnAction(e -> contexte.deconnecter());
        zoneCompte.getChildren().setAll(nom, role, deconnexion);
    }

    /**
     * Retourne l'écran affiché.
     *
     * @return l'écran, ou {@code null} avant le premier affichage
     */
    public Vue getVueAffichee() {
        return vueAffichee;
    }

    /**
     * Indique si le menu propose un écran (l'Administration est cachée à l'habitant).
     *
     * @param vue l'écran
     * @return {@code true} si son bouton est dans le menu
     */
    public boolean proposeEcran(Vue vue) {
        return boutons.containsKey(vue);
    }

    /**
     * Retourne le contrôle du temps de la barre du haut (utile pour les tests).
     *
     * @return le contrôle du temps
     */
    public ControleTemps getControleTemps() {
        return controleTemps;
    }

    /**
     * Retourne le notificateur, qui affiche les notifications de la fenêtre (T11.3).
     *
     * @return le notificateur
     */
    public Notificateur getNotificateur() {
        return notificateur;
    }
}
