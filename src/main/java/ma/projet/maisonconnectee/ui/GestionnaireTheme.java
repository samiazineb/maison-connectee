package ma.projet.maisonconnectee.ui;

import java.util.Objects;

import javafx.application.Application;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Scene;

/**
 * Gère le thème courant de l'application (T3.5).
 *
 * <p>Le thème est une <b>propriété observable</b> : n'importe quel écran peut la modifier
 * (bouton de la barre du haut, interrupteur des Réglages) ou l'observer, et le changement
 * s'applique aussitôt à toute la fenêtre. C'est le pattern <b>Observer</b>, fourni
 * directement par les propriétés JavaFX.
 */
public class GestionnaireTheme {

    private final ObjectProperty<Theme> theme = new SimpleObjectProperty<>(this, "theme", Theme.SOMBRE);
    private Scene scene;

    /** Crée le gestionnaire ; le thème est réappliqué à chaque changement. */
    public GestionnaireTheme() {
        theme.addListener((obs, ancien, nouveau) -> appliquer());
    }

    /**
     * Branche le gestionnaire sur la scène de la fenêtre et applique le thème courant.
     *
     * @param scene la scène principale
     */
    public void attacher(Scene scene) {
        this.scene = Objects.requireNonNull(scene);
        appliquer();
    }

    private void appliquer() {
        Theme courant = theme.get();
        // Rien à faire tant qu'aucune fenêtre n'est attachée (par exemple quand on recharge
        // une sauvegarde avant d'ouvrir la fenêtre, phase 11) : attacher() appliquera le thème.
        if (scene == null) {
            return;
        }
        // 1) Thème AtlantaFX : s'applique à toute l'application.
        Application.setUserAgentStylesheet(courant.getFeuilleAtlantaFx());
        // 2) Notre palette : classe CSS sur la racine de la fenêtre.
        if (scene.getRoot() != null) {
            for (Theme t : Theme.values()) {
                if (t.getClasseCss() != null) {
                    scene.getRoot().getStyleClass().remove(t.getClasseCss());
                }
            }
            if (courant.getClasseCss() != null) {
                scene.getRoot().getStyleClass().add(courant.getClasseCss());
            }
        }
    }

    /** Passe au thème inverse (clair ↔ sombre). */
    public void basculer() {
        theme.set(theme.get().inverse());
    }

    /**
     * La propriété du thème courant.
     *
     * @return la propriété
     */
    public ObjectProperty<Theme> themeProperty() {
        return theme;
    }

    /**
     * Retourne le thème courant.
     *
     * @return le thème
     */
    public Theme getTheme() {
        return theme.get();
    }

    /**
     * Change le thème.
     *
     * @param nouveau le nouveau thème
     */
    public void setTheme(Theme nouveau) {
        theme.set(Objects.requireNonNull(nouveau));
    }
}
