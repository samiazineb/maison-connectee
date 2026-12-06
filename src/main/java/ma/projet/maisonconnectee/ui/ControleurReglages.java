package ma.projet.maisonconnectee.ui;

import java.util.Locale;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.ui.composant.Interrupteur;

/**
 * Contrôleur de l'écran « Réglages » (T3.5).
 *
 * <p>Il propose la bascule entre thème clair et sombre (même effet que le bouton de la barre
 * du haut : les deux observent le même {@link GestionnaireTheme}) et rappelle les réglages lus
 * dans {@code application.properties} (T0.4).
 */
public class ControleurReglages {

    private final ContexteApplication contexte;
    // Version « booléenne » du thème, pour pouvoir la lier à un interrupteur.
    private final BooleanProperty themeSombre = new SimpleBooleanProperty(this, "themeSombre");

    @FXML
    private HBox ligneTheme;
    @FXML
    private Label prixKwh;
    @FXML
    private Label vitesse;
    @FXML
    private Label langue;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurReglages(ContexteApplication contexte) {
        this.contexte = contexte;
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        GestionnaireTheme gestionnaire = contexte.getTheme();
        // Thème -> interrupteur
        themeSombre.set(gestionnaire.getTheme() == Theme.SOMBRE);
        gestionnaire.themeProperty().addListener((obs, ancien, nouveau) -> themeSombre.set(nouveau == Theme.SOMBRE));
        // Interrupteur -> thème
        themeSombre.addListener((obs, ancien, sombre) -> gestionnaire.setTheme(sombre ? Theme.SOMBRE : Theme.CLAIR));

        Interrupteur interrupteur = new Interrupteur();
        interrupteur.selectionneProperty().bindBidirectional(themeSombre);
        ligneTheme.getChildren().add(interrupteur);

        prixKwh.setText(String.format(Locale.ROOT, "%.2f MAD", Configuration.prixKwh()));
        vitesse.setText("×" + Configuration.vitesseSimulation());
        langue.setText(Configuration.langue());
    }
}
