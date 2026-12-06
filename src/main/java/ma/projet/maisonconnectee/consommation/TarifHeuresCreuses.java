package ma.projet.maisonconnectee.consommation;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/**
 * Tarif heures pleines / heures creuses (T7.5) : le kWh coûte moins cher la nuit.
 *
 * <p>La plage creuse peut passer minuit (par exemple de 22:00 à 06:00).
 *
 * @param prixPleines  prix du kWh en heures pleines (MAD)
 * @param prixCreuses  prix du kWh en heures creuses (MAD)
 * @param debutCreuses début des heures creuses (inclus)
 * @param finCreuses   fin des heures creuses (exclue)
 */
public record TarifHeuresCreuses(double prixPleines, double prixCreuses,
                                 LocalTime debutCreuses, LocalTime finCreuses) implements Tarif {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH'h'mm");

    /** Vérifie les prix et la plage horaire. */
    public TarifHeuresCreuses {
        if (!(prixPleines > 0) || !(prixCreuses > 0)) {
            throw new IllegalArgumentException("Les prix du kWh doivent être positifs");
        }
        Objects.requireNonNull(debutCreuses, "Le début des heures creuses est obligatoire");
        Objects.requireNonNull(finCreuses, "La fin des heures creuses est obligatoire");
        if (debutCreuses.equals(finCreuses)) {
            throw new IllegalArgumentException("La plage des heures creuses est vide");
        }
    }

    @Override
    public boolean estHeureCreuse(LocalDateTime instant) {
        LocalTime heure = instant.toLocalTime();
        if (debutCreuses.isBefore(finCreuses)) {
            // Plage dans la journée, par exemple 12:00 → 14:00
            return !heure.isBefore(debutCreuses) && heure.isBefore(finCreuses);
        }
        // Plage qui passe minuit, par exemple 22:00 → 06:00
        return !heure.isBefore(debutCreuses) || heure.isBefore(finCreuses);
    }

    @Override
    public double prixKwh(LocalDateTime instant) {
        return estHeureCreuse(instant) ? prixCreuses : prixPleines;
    }

    @Override
    public String getNom() {
        return "Heures pleines / creuses";
    }

    @Override
    public String decrire() {
        return String.format(Locale.ROOT, "%.2f MAD/kWh en heures pleines, %.2f MAD/kWh de %s à %s",
                prixPleines, prixCreuses, debutCreuses.format(HEURE), finCreuses.format(HEURE));
    }

    @Override
    public String toString() {
        return getNom();
    }
}
