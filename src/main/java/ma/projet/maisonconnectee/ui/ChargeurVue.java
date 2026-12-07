package ma.projet.maisonconnectee.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Constructor;
import java.net.URL;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import ma.projet.maisonconnectee.i18n.Messages;

/**
 * Charge un fichier FXML et donne le {@link ContexteApplication} à son contrôleur (T3.1).
 *
 * <p>Par défaut, JavaFX crée les contrôleurs avec un constructeur <i>sans paramètre</i>. On lui
 * fournit ici une « fabrique de contrôleurs » : si le contrôleur a un constructeur qui prend un
 * {@code ContexteApplication}, c'est celui-là qui est utilisé. Le contrôleur reçoit ainsi la
 * maison, le bus et l'horloge dès sa création (<b>injection de dépendances</b>).
 */
public final class ChargeurVue {

    // Clé sous laquelle le contrôleur d'un écran est rangé dans les propriétés de sa racine.
    private static final String CLE_CONTROLEUR = "maison-connectee.controleur";

    private ChargeurVue() {
        // Classe utilitaire.
    }

    /**
     * Charge un fichier FXML.
     *
     * @param cheminFxml chemin du fichier dans les ressources, par exemple
     *                   {@code "/ma/projet/maisonconnectee/ui/pieces.fxml"}
     * @param contexte   le contexte à transmettre au contrôleur
     * @return la racine de l'écran chargé
     * @throws UncheckedIOException si le fichier est introuvable ou invalide
     */
    public static Parent charger(String cheminFxml, ContexteApplication contexte) {
        URL url = ChargeurVue.class.getResource(cheminFxml);
        if (url == null) {
            throw new UncheckedIOException(new IOException("Fichier FXML introuvable : " + cheminFxml));
        }
        // Les textes « %cle » du FXML sont pris dans la langue choisie (T11.2).
        FXMLLoader chargeur = new FXMLLoader(url, Messages.bundle());
        chargeur.setControllerFactory(classe -> creerControleur(classe, contexte));
        try {
            Parent racine = chargeur.load();
            // On mémorise le contrôleur sur la racine, pour le retrouver plus tard (T3.3).
            if (chargeur.getController() != null) {
                racine.getProperties().put(CLE_CONTROLEUR, chargeur.getController());
            }
            return racine;
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de charger " + cheminFxml, e);
        }
    }

    /**
     * Retrouve le contrôleur d'un écran chargé par {@link #charger(String, ContexteApplication)}.
     *
     * @param racine la racine de l'écran
     * @return le contrôleur, ou {@code null} si l'écran n'en a pas
     */
    public static Object controleurDe(Parent racine) {
        return racine.getProperties().get(CLE_CONTROLEUR);
    }

    // Utilise le constructeur (ContexteApplication) s'il existe, sinon le constructeur vide.
    private static Object creerControleur(Class<?> classe, ContexteApplication contexte) {
        try {
            try {
                Constructor<?> avecContexte = classe.getConstructor(ContexteApplication.class);
                return avecContexte.newInstance(contexte);
            } catch (NoSuchMethodException e) {
                return classe.getConstructor().newInstance();
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Impossible de créer le contrôleur " + classe.getName(), e);
        }
    }
}
