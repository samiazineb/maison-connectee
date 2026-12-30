package ma.projet.maisonconnectee.ui;

import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Adapte la fenêtre à l'écran : elle s'ouvre agrandie, et sa taille « normale » ne dépasse
 * jamais la place disponible (petit écran, ou mise à l'échelle de Windows à 125 % ou 150 %).
 */
public final class TailleFenetre {

    private static final double LARGEUR = 1200;
    private static final double HAUTEUR = 760;
    private static final double LARGEUR_MIN = 980;
    private static final double HAUTEUR_MIN = 640;
    /** Part de l'écran occupée au plus par la fenêtre non agrandie. */
    private static final double PART_ECRAN = 0.9;

    private TailleFenetre() {
    }

    /**
     * Prépare la fenêtre avant son premier affichage : taille minimale et ouverture agrandie.
     *
     * @param fenetre la fenêtre de l'application
     */
    public static void preparer(Stage fenetre) {
        // Zone visible : l'écran sans la barre des tâches, mise à l'échelle comprise.
        Rectangle2D ecran = Screen.getPrimary().getVisualBounds();
        fenetre.setMinWidth(Math.min(LARGEUR_MIN, ecran.getWidth() * PART_ECRAN));
        fenetre.setMinHeight(Math.min(HAUTEUR_MIN, ecran.getHeight() * PART_ECRAN));
        fenetre.setMaximized(true);
    }

    /**
     * Crée une scène à la bonne taille : celle de la scène déjà affichée (pour que la fenêtre ne
     * change pas de taille en passant de la connexion à l'application), sinon une taille qui
     * tient dans l'écran.
     *
     * @param fenetre la fenêtre qui recevra la scène
     * @param racine  le contenu de la scène
     * @return la nouvelle scène
     */
    public static Scene creerScene(Stage fenetre, Parent racine) {
        Scene actuelle = fenetre.getScene();
        if (actuelle != null) {
            return new Scene(racine, actuelle.getWidth(), actuelle.getHeight());
        }
        Rectangle2D ecran = Screen.getPrimary().getVisualBounds();
        return new Scene(racine, Math.min(LARGEUR, ecran.getWidth() * PART_ECRAN),
                Math.min(HAUTEUR, ecran.getHeight() * PART_ECRAN));
    }
}
