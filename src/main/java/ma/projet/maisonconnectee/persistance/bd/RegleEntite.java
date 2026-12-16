package ma.projet.maisonconnectee.persistance.bd;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.regle.Priorite;

/**
 * Une ligne de la table {@code regle}. Sa condition est rangée dans {@code condition_regle},
 * sa commande dans {@code commande}.
 *
 * @param id                   le numéro (0 pour une règle pas encore enregistrée)
 * @param nom                  le nom
 * @param priorite             la priorité en cas de conflit
 * @param antiRebondSecondes   le délai minimal entre deux déclenchements
 * @param active               vrai si la règle est active
 * @param declenchements       le nombre de déclenchements
 * @param dernierDeclenchement l'heure simulée du dernier déclenchement, ou {@code null}
 * @param ordre                la position d'affichage
 */
public record RegleEntite(int id, String nom, Priorite priorite, long antiRebondSecondes, boolean active,
                          int declenchements, LocalDateTime dernierDeclenchement, int ordre) {
}
