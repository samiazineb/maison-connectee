package ma.projet.maisonconnectee.scenario;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Programmation quotidienne d'un scénario : « tous les jours à 23:00 » (T5.4).
 *
 * <p>{@code record} immuable : pour changer l'heure ou l'activer, on crée une nouvelle
 * programmation (voir {@link #activee(boolean)}).
 *
 * @param heure  l'heure de déclenchement, chaque jour
 * @param active {@code false} pour suspendre la programmation sans la perdre
 */
public record Programmation(LocalTime heure, boolean active) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    /** Vérifie que l'heure est donnée, et ignore les secondes. */
    public Programmation {
        Objects.requireNonNull(heure, "L'heure est obligatoire");
        heure = heure.withSecond(0).withNano(0);
    }

    /**
     * Indique si l'heure programmée est passée entre deux instants de la simulation.
     *
     * <p>L'horloge avance par bonds (jusqu'à une heure par battement à ×3600) : on ne peut pas
     * attendre qu'elle tombe <i>exactement</i> sur 23:00. On regarde donc si 23:00 se trouve dans
     * l'intervalle {@code ]avant, maintenant]}, en gérant le passage à minuit.
     *
     * @param avant      l'instant du battement précédent (exclu)
     * @param maintenant l'instant du battement actuel (inclus)
     * @return {@code true} si la programmation doit se déclencher
     */
    public boolean doitSeDeclencher(LocalDateTime avant, LocalDateTime maintenant) {
        if (!active || !maintenant.isAfter(avant)) {
            return false;
        }
        // On essaie l'heure programmée le jour de « avant », puis les jours suivants.
        for (LocalDateTime candidat = avant.toLocalDate().atTime(heure);
             !candidat.isAfter(maintenant);
             candidat = candidat.plusDays(1)) {
            if (candidat.isAfter(avant)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Retourne une copie activée ou désactivée de cette programmation.
     *
     * @param valeur {@code true} pour activer
     * @return la nouvelle programmation
     */
    public Programmation activee(boolean valeur) {
        return new Programmation(heure, valeur);
    }

    @Override
    public String toString() {
        return "chaque jour à " + heure.format(FORMAT) + (active ? "" : " (suspendue)");
    }
}
