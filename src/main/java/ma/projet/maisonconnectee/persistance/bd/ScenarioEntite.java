package ma.projet.maisonconnectee.persistance.bd;

import java.time.LocalTime;

/**
 * Une ligne de la table {@code scenario}.
 *
 * @param id             le numéro (0 pour un scénario pas encore enregistré)
 * @param nom            le nom, unique
 * @param heure          l'heure de lancement automatique, ou {@code null} (lancement manuel)
 * @param programmeActif vrai si la programmation est active ({@code null} sans programmation)
 * @param ordre          la position d'affichage
 */
public record ScenarioEntite(int id, String nom, LocalTime heure, Boolean programmeActif, int ordre) {
}
