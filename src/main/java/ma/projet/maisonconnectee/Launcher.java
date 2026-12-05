package ma.projet.maisonconnectee;

import javafx.application.Application;

/**
 * Classe de lancement de l'application.
 *
 * Astuce importante : cette classe n'hérite PAS de Application.
 * Cela évite l'erreur "JavaFX runtime components are missing"
 * lorsqu'on lance l'application depuis VS Code (bouton Run).
 *
 * ==> C'est CE fichier qu'on lance pour démarrer l'application.
 */
public class Launcher {
    public static void main(String[] args) {
        Application.launch(MainApp.class, args);
    }
}
