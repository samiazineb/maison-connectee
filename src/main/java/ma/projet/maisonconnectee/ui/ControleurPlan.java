package ma.projet.maisonconnectee.ui;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import ma.projet.maisonconnectee.ui.modele.AppareilVM;
import ma.projet.maisonconnectee.ui.plan.PlanMaison;
import ma.projet.maisonconnectee.ui.plan.Vue2D;
import ma.projet.maisonconnectee.ui.plan.Vue3D;

/**
 * Contrôleur de l'écran « Plan de la maison » : le jumeau numérique (Phase 4).
 *
 * <p>Il affiche la maison de deux façons, à partir du même {@link PlanMaison} :
 * <ul>
 *   <li>un <b>plan 2D</b> d'architecte, vu de dessus ({@link Vue2D}) ;</li>
 *   <li>une <b>maquette 3D</b> qu'on fait pivoter à la souris ({@link Vue3D}).</li>
 * </ul>
 * Dans les deux, cliquer un appareil le pilote (T4.3) et les capteurs se voient en direct :
 * température (calque thermique), présence, fumée, ouverture (T4.4). La lumière suit l'heure
 * simulée : les pièces s'assombrissent la nuit et les lampes allumées éclairent le sol.
 */
public class ControleurPlan implements EcranRafraichissable {

    private static final String AIDE_2D = "Molette : zoom  ·  Glisser : déplacer  ·  Clic sur un appareil : le piloter";
    private static final String AIDE_3D = "Glisser : faire pivoter  ·  Molette : zoom  ·  Clic sur un appareil : le piloter";

    private final ContexteApplication contexte;
    private final PlanMaison plan = PlanMaison.demo();
    private final List<AppareilVM> viewModels = new ArrayList<>();
    private Vue2D vue2D;
    private Vue3D vue3D;

    @FXML
    private StackPane zonePlan;
    @FXML
    private ToggleGroup groupeVues;
    @FXML
    private ToggleButton bouton3D;
    @FXML
    private ToggleButton boutonThermique;
    @FXML
    private Label aide;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurPlan(ContexteApplication contexte) {
        this.contexte = contexte;
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        for (Appareil appareil : contexte.getMaison().getAppareils()) {
            viewModels.add(new AppareilVM(appareil));
        }
        vue2D = new Vue2D(plan, viewModels, this::rafraichir);
        zonePlan.getChildren().add(vue2D);
        aide.setText(AIDE_2D);

        if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
            bouton3D.setDisable(true);
            bouton3D.setTooltip(new Tooltip("La 3D n'est pas prise en charge sur cet ordinateur"));
        }
        groupeVues.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null) {
                ancien.setSelected(true); // une vue reste toujours choisie
            } else {
                afficherVue(nouveau == bouton3D);
            }
        });
        boutonThermique.selectedProperty().addListener(obs -> rafraichir());

        rafraichir();
        // L'horloge publie depuis son propre fil ; Platform.runLater ramène la mise à jour
        // sur le fil de JavaFX (seul autorisé à modifier l'écran).
        contexte.getBus().abonner(TicTacEvenement.class, e -> Platform.runLater(this::rafraichir));
    }

    private void afficherVue(boolean en3D) {
        if (en3D && vue3D == null) {
            vue3D = new Vue3D(plan, viewModels, this::rafraichir); // construite au premier affichage
            zonePlan.getChildren().add(vue3D);
        }
        vue2D.setVisible(!en3D);
        if (vue3D != null) {
            vue3D.setVisible(en3D);
        }
        aide.setText(en3D ? AIDE_3D : AIDE_2D);
        rafraichir();
    }

    @FXML
    private void recentrer() {
        vue2D.recentrer();
        if (vue3D != null) {
            vue3D.recentrer();
        }
    }

    /** Relit la maison et met à jour la vue affichée. */
    @Override
    public void rafraichir() {
        viewModels.forEach(AppareilVM::rafraichir);
        double nuit = facteurNuit(contexte.getHorloge().maintenant());
        boolean thermique = boutonThermique.isSelected();
        vue2D.rafraichir(nuit, thermique);
        if (vue3D != null && vue3D.isVisible()) {
            vue3D.rafraichir(nuit, thermique);
        }
    }

    /**
     * Degré d'obscurité à un instant : 0 en journée (8 h - 18 h), 1 la nuit, avec une aube et
     * un crépuscule progressifs.
     *
     * @param instant l'heure simulée
     * @return de 0 (jour) à 1 (nuit)
     */
    static double facteurNuit(LocalDateTime instant) {
        double h = instant.getHour() + instant.getMinute() / 60.0;
        if (h >= 8 && h <= 18) {
            return 0;
        }
        if (h > 5.5 && h < 8) {
            return 1 - lisser((h - 5.5) / 2.5);
        }
        if (h > 18 && h < 20.5) {
            return lisser((h - 18) / 2.5);
        }
        return 1;
    }

    private static double lisser(double t) {
        return t * t * (3 - 2 * t);
    }
}
