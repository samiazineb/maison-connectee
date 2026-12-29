package ma.projet.maisonconnectee.securite;

import ma.projet.maisonconnectee.i18n.Messages;

/**
 * Levée quand un compte tente une opération que son rôle n'autorise pas.
 *
 * <p>Les écrans cachent déjà les boutons interdits ; cette exception est la seconde barrière,
 * côté service : même un appel direct est refusé.
 */
public class AccesRefuseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Crée l'exception.
     *
     * @param utilisateur le compte qui a tenté l'opération ({@code null} : personne n'est connecté)
     * @param permission  la permission qui manquait
     */
    public AccesRefuseException(Utilisateur utilisateur, Permission permission) {
        super(Messages.t("securite.accesRefuse",
                utilisateur == null ? "?" : utilisateur.identifiant(), Messages.t("permission." + permission.name())));
    }
}
