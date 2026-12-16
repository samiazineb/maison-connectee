package ma.projet.maisonconnectee.persistance.bd;

import java.time.LocalDateTime;

/**
 * La ligne unique de la table {@code maison} : le nom, l'heure simulée et les préférences.
 *
 * @param nom               le nom de la maison
 * @param versionFormat     la version du format de sauvegarde
 * @param instantSimule     l'heure simulée au moment de la sauvegarde
 * @param origineHistorique le début de l'historique de consommation
 * @param enregistreLe      l'heure réelle de la sauvegarde
 * @param theme             le thème (CLAIR ou SOMBRE)
 * @param langue            le code de la langue (fr, en, ar)
 * @param tarif             le nom du tarif choisi
 * @param vitesse           la vitesse de la simulation
 * @param modeAssistant     le mode de l'assistant
 */
public record MaisonEntite(String nom, int versionFormat, LocalDateTime instantSimule,
                           LocalDateTime origineHistorique, LocalDateTime enregistreLe, String theme,
                           String langue, String tarif, Integer vitesse, String modeAssistant) {
}
