package ma.projet.maisonconnectee.regle.condition;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Condition sur l'heure simulée : l'heure est dans une plage, par exemple « entre 22:00 et
 * 06:00 » (T6.2).
 *
 * <p>La plage peut passer minuit : de 22:00 à 06:00, la condition est vraie à 23:30 comme à
 * 02:00. Le début est compris mais pas la fin : de 22:00 à 06:00, la condition est vraie à
 * 22:00 pile, et ne l'est plus à 06:00.
 */
public class ConditionHeure implements Condition {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final LocalTime debut;
    private final LocalTime fin;

    /**
     * Crée la condition « l'heure est entre début et fin ».
     *
     * @param debut début de la plage (compris)
     * @param fin   fin de la plage (non comprise) ; peut être avant le début si la plage passe minuit
     * @throws NullPointerException     si l'une des heures est {@code null}
     * @throws IllegalArgumentException si la plage commence et finit à la même heure
     */
    public ConditionHeure(LocalTime debut, LocalTime fin) {
        this.debut = Objects.requireNonNull(debut, "L'heure de début est obligatoire");
        this.fin = Objects.requireNonNull(fin, "L'heure de fin est obligatoire");
        if (debut.equals(fin)) {
            throw new IllegalArgumentException(
                    "Une plage horaire ne peut pas commencer et finir à la même heure : " + debut.format(FORMAT));
        }
    }

    /**
     * Indique si l'heure de l'instant donné est dans la plage.
     *
     * @param instant l'heure simulée actuelle
     * @return {@code true} si l'heure est entre le début (compris) et la fin (non comprise)
     * @throws NullPointerException si l'instant est {@code null}
     */
    @Override
    public boolean estVerifiee(LocalDateTime instant) {
        LocalTime heure = Objects.requireNonNull(instant, "L'instant est obligatoire").toLocalTime();
        boolean apresDebut = !heure.isBefore(debut);
        boolean avantFin = heure.isBefore(fin);
        // Plage dans la journée (08:00 -> 18:00) : il faut les deux.
        // Plage qui passe minuit (22:00 -> 06:00) : l'un des deux suffit.
        return debut.isBefore(fin) ? apresDebut && avantFin : apresDebut || avantFin;
    }

    @Override
    public String decrire() {
        return "heure entre " + debut.format(FORMAT) + " et " + fin.format(FORMAT);
    }

    /**
     * Retourne le début de la plage.
     *
     * @return l'heure de début (comprise)
     */
    public LocalTime getDebut() {
        return debut;
    }

    /**
     * Retourne la fin de la plage.
     *
     * @return l'heure de fin (non comprise)
     */
    public LocalTime getFin() {
        return fin;
    }

    @Override
    public String toString() {
        return decrire();
    }
}
