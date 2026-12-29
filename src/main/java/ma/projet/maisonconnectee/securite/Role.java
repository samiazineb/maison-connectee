package ma.projet.maisonconnectee.securite;

import java.util.EnumSet;
import java.util.Set;

/**
 * Les deux rôles des comptes de l'application.
 *
 * <ul>
 *   <li><b>Administrateur</b> : tous les droits, dont l'écran « Administration » (CRUD des
 *       pièces, des appareils et des comptes).</li>
 *   <li><b>Habitant</b> : pilote la maison, crée et modifie scénarios et règles, mais ne peut
 *       rien supprimer ni administrer.</li>
 * </ul>
 */
public enum Role {

    /** Tous les droits. */
    ADMINISTRATEUR(EnumSet.allOf(Permission.class)),
    /** Pilote la maison, sans rien supprimer ni administrer. */
    HABITANT(EnumSet.of(Permission.PILOTER, Permission.CREER, Permission.MODIFIER));

    private final Set<Permission> permissions;

    Role(Set<Permission> permissions) {
        this.permissions = permissions;
    }

    /**
     * Indique si ce rôle accorde une permission.
     *
     * @param permission la permission demandée
     * @return {@code true} si elle est accordée
     */
    public boolean peut(Permission permission) {
        return permissions.contains(permission);
    }

    /**
     * Retourne les permissions accordées par ce rôle.
     *
     * @return un ensemble non modifiable
     */
    public Set<Permission> getPermissions() {
        return Set.copyOf(permissions);
    }
}
