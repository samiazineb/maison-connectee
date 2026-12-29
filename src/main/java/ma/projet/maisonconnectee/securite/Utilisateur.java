package ma.projet.maisonconnectee.securite;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Un compte de l'application, tel que les écrans le voient : <b>sans</b> son mot de passe.
 * L'empreinte du mot de passe reste dans la base et dans {@link ServiceUtilisateurs}.
 *
 * @param id                 le numéro du compte dans la base
 * @param identifiant        le nom de connexion, unique (par exemple {@code admin})
 * @param nomComplet         le nom affiché (par exemple « Samia Zineb »)
 * @param role               le rôle, qui donne les droits
 * @param actif              {@code false} si le compte est désactivé ou bloqué
 * @param derniereConnexion  la dernière connexion réussie, ou {@code null}
 */
public record Utilisateur(int id, String identifiant, String nomComplet, Role role, boolean actif,
                          LocalDateTime derniereConnexion) {

    /** Vérifie que le compte est complet. */
    public Utilisateur {
        Objects.requireNonNull(identifiant, "L'identifiant est obligatoire");
        Objects.requireNonNull(nomComplet, "Le nom est obligatoire");
        Objects.requireNonNull(role, "Le rôle est obligatoire");
    }

    /**
     * Indique si ce compte a une permission (un compte désactivé n'en a aucune).
     *
     * @param permission la permission demandée
     * @return {@code true} si elle est accordée
     */
    public boolean peut(Permission permission) {
        return actif && role.peut(permission);
    }

    /**
     * Vérifie que ce compte a une permission.
     *
     * @param permission la permission demandée
     * @throws AccesRefuseException si elle n'est pas accordée
     */
    public void verifier(Permission permission) {
        if (!peut(permission)) {
            throw new AccesRefuseException(this, permission);
        }
    }
}
