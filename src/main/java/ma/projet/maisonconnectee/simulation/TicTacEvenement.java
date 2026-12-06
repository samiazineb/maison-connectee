package ma.projet.maisonconnectee.simulation;

import java.time.LocalDateTime;

/**
 * Événement émis à chaque "battement" de l'horloge (T2.1 + T2.2).
 *
 * Il transporte l'instant simulé courant. Les objets intéressés par
 * l'écoulement du temps (affichage de l'heure, capteurs, règles...)
 * s'abonneront à cet événement.
 */
public class TicTacEvenement implements Evenement {

    private final LocalDateTime instant;

    public TicTacEvenement(LocalDateTime instant) {
        this.instant = instant;
    }

    /** @return l'instant simulé au moment du battement. */
    public LocalDateTime getInstant() {
        return instant;
    }
}
