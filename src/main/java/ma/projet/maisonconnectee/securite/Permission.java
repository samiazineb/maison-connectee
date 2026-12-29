package ma.projet.maisonconnectee.securite;

/**
 * Ce qu'un utilisateur a le droit de faire dans l'application.
 *
 * <p>Chaque {@link Role} accorde un ensemble de permissions. Le code ne teste jamais
 * « est-ce un administrateur ? » mais « a-t-il le droit de supprimer ? » : on peut ainsi
 * changer les droits d'un rôle à un seul endroit.
 */
public enum Permission {

    /** Allumer, éteindre, régler les appareils, lancer un scénario, utiliser l'assistant. */
    PILOTER,
    /** Créer un scénario ou une règle d'automatisation. */
    CREER,
    /** Modifier un scénario ou une règle existants. */
    MODIFIER,
    /** Supprimer un scénario ou une règle. */
    SUPPRIMER,
    /** Gérer les pièces, les appareils et les comptes (écran « Administration »). */
    ADMINISTRER,
    /** Effacer la sauvegarde et repartir de la maison de démonstration. */
    REINITIALISER
}
