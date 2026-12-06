package ma.projet.maisonconnectee.regle;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.simulation.Evenement;

/**
 * Événement publié quand une règle voulait agir mais doit attendre (T6.5) : l'un des appareils
 * qu'elle commande vient d'être commandé par une autre règle, au moins aussi prioritaire, dont le
 * délai d'anti-rebond n'est pas écoulé.
 *
 * <p>La règle en attente n'est pas oubliée : elle réessaie à chaque battement de l'horloge, tant
 * que sa condition reste vraie. L'événement n'est publié qu'une fois par attente, pas à chaque
 * battement.
 *
 * @param regle     la règle mise en attente
 * @param bloquante la règle qui commande l'appareil en ce moment
 * @param appareil  l'appareil que les deux règles se disputent
 * @param instant   l'instant simulé où la règle a été mise en attente
 */
public record RegleBloqueeEvenement(Regle regle, Regle bloquante, Appareil appareil,
                                    LocalDateTime instant) implements Evenement {
}
