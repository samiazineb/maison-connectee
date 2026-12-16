package ma.projet.maisonconnectee.persistance.bd;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Une ligne de la table {@code appareil}. Les champs qui peuvent être {@code null} n'ont de
 * sens que pour certains types d'appareils.
 *
 * @param id          le numéro de l'appareil
 * @param pieceId     le numéro de sa pièce
 * @param type        son type
 * @param nom         son nom
 * @param allume      vrai s'il est allumé (ou en marche)
 * @param energieKwh  l'énergie consommée depuis le début, en kWh
 * @param niveau      intensité, ouverture ou vitesse en % (lampe à variateur, volet, ventilateur)
 * @param consigne    température demandée en °C (thermostat, clim, chauffage)
 * @param verrouillee vrai si la serrure est verrouillée
 * @param mesure      dernière mesure (capteurs de température, humidité, luminosité)
 * @param detection   dernière détection (capteurs de mouvement, d'ouverture, de fumée)
 * @param ordre       la position dans sa pièce
 */
public record AppareilEntite(int id, int pieceId, TypeAppareil type, String nom, boolean allume,
                             double energieKwh, Integer niveau, Double consigne, Boolean verrouillee,
                             Double mesure, Boolean detection, int ordre) {
}
