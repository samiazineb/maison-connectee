package ma.projet.maisonconnectee.ui;

import java.util.EnumMap;
import java.util.Map;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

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
        afficher(Vue.TABLEAU_DE_BORD);
    }

    /**
     * Affiche un écran au centre de la fenêtre et sélectionne son bouton dans le menu.
     *
     * @param vue l'écran à afficher
     */
    public void afficher(Vue vue) {
        Parent ecran = ecransCharges.computeIfAbsent(vue,
                v -> ChargeurVue.charger(v.getCheminFxml(), contexte));
        contenu.getChildren().setAll(ecran);
        titreVue.setText(vue.getLibelle());
        sousTitreVue.setText(vue.getSousTitre());
        boutons.get(vue).setSelected(true);
        log.debug("Écran affiché : {}", vue.getLibelle());
    }
}
