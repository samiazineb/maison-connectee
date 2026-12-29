package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * DAO de la table {@code role}. Sa clé est un code texte ({@code ADMINISTRATEUR},
 * {@code HABITANT}) : ce n'est donc pas un {@link Dao} à numéro.
 */
public class RoleDao {

    private final Connection connexion;

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public RoleDao(Connection connexion) {
        this.connexion = Objects.requireNonNull(connexion, "La connexion est obligatoire");
    }

    /**
     * Lit tous les rôles.
     *
     * @return code → libellé, par ordre de code
     * @throws SQLException en cas d'erreur de la base
     */
    public Map<String, String> trouverTous() throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement("SELECT code, libelle FROM role ORDER BY code");
             ResultSet ligne = requete.executeQuery()) {
            Map<String, String> roles = new LinkedHashMap<>();
            while (ligne.next()) {
                roles.put(ligne.getString("code"), ligne.getString("libelle"));
            }
            return roles;
        }
    }

    /**
     * Ajoute un rôle s'il n'existe pas encore.
     *
     * @param code    le code du rôle
     * @param libelle son libellé
     * @return {@code true} s'il vient d'être ajouté
     * @throws SQLException en cas d'erreur de la base
     */
    public boolean creerSiAbsent(String code, String libelle) throws SQLException {
        if (trouverTous().containsKey(code)) {
            return false;
        }
        try (PreparedStatement requete = connexion.prepareStatement("INSERT INTO role (code, libelle) VALUES (?, ?)")) {
            DaoJdbc.lier(requete, code, libelle);
            return requete.executeUpdate() > 0;
        }
    }
}
