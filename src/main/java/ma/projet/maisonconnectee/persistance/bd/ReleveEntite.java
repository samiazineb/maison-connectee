package ma.projet.maisonconnectee.persistance.bd;

import java.time.LocalDateTime;

/**
 * Une ligne de la table {@code releve_consommation} : l'énergie consommée par un appareil
 * pendant un créneau de 5 minutes.
 *
 * @param debut      le début du créneau
 * @param appareilId l'appareil
 * @param energieKwh l'énergie consommée, en kWh (strictement positive)
 */
public record ReleveEntite(LocalDateTime debut, int appareilId, double energieKwh) {
}
