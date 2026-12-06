package ma.projet.maisonconnectee.regle;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.simulation.Evenement;

/**
 * Événement publié sur l'EventBus chaque fois qu'une règle agit (T6.3).
 *
 * <p>Grâce au bus (pattern Observer, phase 2), l'écran des règles est prévenu qu'une règle s'est
 * déclenchée toute seule pendant la simulation, sans que le moteur de règles le connaisse.
 *
 * @param regle   la règle qui a agi
 * @param instant l'instant simulé du déclenchement
 * @param erreur  le message d'erreur si l'action a échoué, ou {@code null} si elle a réussi
 */
public record RegleDeclencheeEvenement(Regle regle, LocalDateTime instant, String erreur) implements Evenement {

    /**
     * Indique si l'action de la règle s'est bien passée.
     *
     * @return {@code true} s'il n'y a pas eu d'erreur
     */
    public boolean reussie() {
        return erreur == null;
    }
}
