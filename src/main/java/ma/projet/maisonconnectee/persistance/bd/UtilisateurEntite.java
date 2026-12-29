package ma.projet.maisonconnectee.persistance.bd;

import java.time.LocalDateTime;

/**
 * Une ligne de la table {@code utilisateur}.
 *
 * @param id                le numéro (0 pour un compte pas encore enregistré)
 * @param identifiant       le nom de connexion, unique
 * @param nomComplet        le nom affiché
 * @param roleCode          le code du rôle ({@code ADMINISTRATEUR} ou {@code HABITANT})
 * @param motDePasse        l'empreinte PBKDF2 du mot de passe (jamais le mot de passe en clair)
 * @param actif             {@code false} si le compte est désactivé ou bloqué
 * @param echecsConnexion   le nombre d'échecs de connexion de suite
 * @param creeLe            la date de création
 * @param derniereConnexion la dernière connexion réussie, ou {@code null}
 */
public record UtilisateurEntite(int id, String identifiant, String nomComplet, String roleCode, String motDePasse,
                                boolean actif, int echecsConnexion, LocalDateTime creeLe,
                                LocalDateTime derniereConnexion) {

    /**
     * Retourne une copie avec d'autres valeurs modifiables par l'administrateur.
     *
     * @param nouveauNom   le nom affiché
     * @param nouveauRole  le code du rôle
     * @param estActif     le compte est-il actif ?
     * @param empreinte    l'empreinte du mot de passe
     * @param echecs       le nombre d'échecs de connexion
     * @return la copie
     */
    public UtilisateurEntite avec(String nouveauNom, String nouveauRole, boolean estActif, String empreinte, int echecs) {
        return new UtilisateurEntite(id, identifiant, nouveauNom, nouveauRole, empreinte, estActif, echecs, creeLe,
                derniereConnexion);
    }
}
