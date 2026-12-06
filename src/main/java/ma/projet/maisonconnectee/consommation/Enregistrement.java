package ma.projet.maisonconnectee.consommation;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.domain.Appareil;

/**
 * Un enregistrement horodaté de l'historique (T7.1) : l'énergie consommée par un appareil
 * pendant un créneau de 5 minutes.
 *
 * @param creneau    début du créneau (minutes multiples de 5)
 * @param appareil   l'appareil
 * @param energieKwh l'énergie consommée pendant le créneau, en kWh
 */
public record Enregistrement(LocalDateTime creneau, Appareil appareil, double energieKwh) {
}
