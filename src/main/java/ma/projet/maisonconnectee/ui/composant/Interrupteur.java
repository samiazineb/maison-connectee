package ma.projet.maisonconnectee.ui.composant;

import javafx.animation.TranslateTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

/**
 * Interrupteur on/off animé, comme ceux de la maquette (T3.2).
 *
 * <p>JavaFX ne fournit pas ce type de contrôle : on le crée en <b>héritant</b> de
 * {@link StackPane} (une piste arrondie + un bouton rond qui glisse). Son état est une
 * <b>propriété JavaFX</b> ({@link #selectionneProperty()}) : on peut la lier (binding) à une
 * autre propriété, et toute modification est vue des deux côtés.
 *
 * <p>Il se pilote à la souris (clic) et au clavier (barre d'espace).
 */
public class Interrupteur extends StackPane {

    private static final PseudoClass SELECTIONNE = PseudoClass.getPseudoClass("selected");
    private static final double DEPLACEMENT = 20; // distance parcourue par le bouton rond

    private final BooleanProperty selectionne = new SimpleBooleanProperty(this, "selectionne", false);
    private final Circle bouton = new Circle(9);
    private final TranslateTransition animation = new TranslateTransition(Duration.millis(160), bouton);

    /** Crée un interrupteur sur « off ». */
    public Interrupteur() {
        getStyleClass().add("interrupteur");
        Region piste = new Region();
        piste.getStyleClass().add("piste");
        bouton.getStyleClass().add("bouton");
        setAlignment(Pos.CENTER_LEFT);
        StackPane.setAlignment(bouton, Pos.CENTER_LEFT);
        StackPane.setMargin(bouton, new Insets(0, 0, 0, 3)); // petit espace entre le bord et le bouton
        getChildren().addAll(piste, bouton);
        setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setFocusTraversable(true);

        // L'apparence suit la propriété, quelle que soit l'origine du changement
        // (clic de l'utilisateur ou binding depuis le modèle).
        // On n'anime que si l'interrupteur est déjà affiché ; sinon (création de la carte),
        // le bouton rond est placé directement à la bonne position.
        selectionne.addListener((obs, ancien, actif) -> mettreAJourApparence(actif, getScene() != null));
        mettreAJourApparence(false, false);

        setOnMouseClicked(e -> basculer());
        setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.SPACE) {
                basculer();
                e.consume();
            }
        });
    }

    /** Inverse l'état, sauf si l'interrupteur est désactivé. */
    public void basculer() {
        if (!isDisabled()) {
            selectionne.set(!selectionne.get());
        }
    }

    private void mettreAJourApparence(boolean actif, boolean anime) {
        pseudoClassStateChanged(SELECTIONNE, actif);
        double cible = actif ? DEPLACEMENT : 0;
        if (anime) {
            animation.stop();
            animation.setToX(cible);
            animation.play();
        } else {
            bouton.setTranslateX(cible);
        }
    }

    /**
     * La propriété « allumé / éteint » de l'interrupteur, à lier avec {@code bindBidirectional}.
     *
     * @return la propriété
     */
    public BooleanProperty selectionneProperty() {
        return selectionne;
    }

    /**
     * Indique si l'interrupteur est sur « on ».
     *
     * @return {@code true} si sélectionné
     */
    public boolean isSelectionne() {
        return selectionne.get();
    }

    /**
     * Change l'état de l'interrupteur.
     *
     * @param valeur {@code true} pour « on »
     */
    public void setSelectionne(boolean valeur) {
        selectionne.set(valeur);
    }
}
