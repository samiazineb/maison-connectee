package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

/** DAO de la table {@code utilisateur} (les comptes de connexion). */
public class UtilisateurDao extends DaoJdbc<UtilisateurEntite> {

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public UtilisateurDao(Connection connexion) {
        super(connexion);
    }

    @Override
    protected String table() {
        return "utilisateur";
    }

    @Override
    protected String ordreDeTri() {
        return "identifiant";
    }

    @Override
    protected UtilisateurEntite lire(ResultSet ligne) throws SQLException {
        return new UtilisateurEntite(ligne.getInt("id"), ligne.getString("identifiant"), ligne.getString("nom_complet"),
                ligne.getString("role_code"), ligne.getString("mot_de_passe"), ligne.getBoolean("actif"),
                ligne.getInt("echecs_connexion"), dateHeure(ligne, "cree_le"), dateHeure(ligne, "derniere_connexion"));
    }

    @Override
    public int inserer(UtilisateurEntite u) throws SQLException {
        return insererAvecCle("INSERT INTO utilisateur (identifiant, nom_complet, role_code, mot_de_passe, actif, "
                        + "echecs_connexion, cree_le, derniere_connexion) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                u.identifiant(), u.nomComplet(), u.roleCode(), u.motDePasse(), u.actif(), u.echecsConnexion(),
                u.creeLe(), u.derniereConnexion());
    }

    @Override
    public boolean modifier(UtilisateurEntite u) throws SQLException {
        return executer("UPDATE utilisateur SET nom_complet = ?, role_code = ?, mot_de_passe = ?, actif = ?, "
                        + "echecs_connexion = ?, derniere_connexion = ? WHERE id = ?",
                u.nomComplet(), u.roleCode(), u.motDePasse(), u.actif(), u.echecsConnexion(), u.derniereConnexion(),
                u.id()) > 0;
    }

    /**
     * Cherche un compte par son identifiant (sans tenir compte des majuscules).
     *
     * @param identifiant l'identifiant de connexion
     * @return le compte, s'il existe
     * @throws SQLException en cas d'erreur de la base
     */
    public Optional<UtilisateurEntite> trouverParIdentifiant(String identifiant) throws SQLException {
        return lister("SELECT * FROM utilisateur WHERE LOWER(identifiant) = LOWER(?)", identifiant).stream().findFirst();
    }

    /**
     * Compte les comptes actifs d'un rôle (pour ne jamais retirer le dernier administrateur).
     *
     * @param roleCode le code du rôle
     * @return le nombre de comptes actifs de ce rôle
     * @throws SQLException en cas d'erreur de la base
     */
    public int compterActifs(String roleCode) throws SQLException {
        return lister("SELECT * FROM utilisateur WHERE role_code = ? AND actif = TRUE", roleCode).size();
    }

    /**
     * Enregistre le résultat d'une tentative de connexion.
     *
     * @param id         le numéro du compte
     * @param echecs     le nouveau nombre d'échecs de suite
     * @param actif      le compte reste-t-il actif ?
     * @param connexion  l'instant de la connexion réussie, ou {@code null} après un échec
     * @throws SQLException en cas d'erreur de la base
     */
    public void enregistrerTentative(int id, int echecs, boolean actif, LocalDateTime connexion) throws SQLException {
        if (connexion == null) {
            executer("UPDATE utilisateur SET echecs_connexion = ?, actif = ? WHERE id = ?", echecs, actif, id);
        } else {
            executer("UPDATE utilisateur SET echecs_connexion = ?, actif = ?, derniere_connexion = ? WHERE id = ?",
                    echecs, actif, connexion, id);
        }
    }
}
