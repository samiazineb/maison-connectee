package ma.projet.maisonconnectee.consommation;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Le même prix à toute heure (T7.4).
 *
 * @param prix le prix en MAD par kWh, strictement positif
 */
public record TarifUnique(double prix) implements Tarif {

    /** Vérifie que le prix est positif. */
    public TarifUnique {
        if (!(prix > 0)) {
            throw new IllegalArgumentException("Le prix du kWh doit être positif : " + prix);
        }
    }

    @Override
    public double prixKwh(LocalDateTime instant) {
        return prix;
    }

    @Override
    public String getNom() {
        return "Tarif unique";
    }

    @Override
    public String decrire() {
        return String.format(Locale.ROOT, "%.2f MAD/kWh", prix);
    }

    @Override
    public String toString() {
        return getNom();
    }
}
