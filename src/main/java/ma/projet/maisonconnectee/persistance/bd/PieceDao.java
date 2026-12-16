package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** DAO de la table {@code piece}. */
public class PieceDao extends DaoJdbc<PieceEntite> {

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public PieceDao(Connection connexion) {
        super(connexion);
    }

    @Override
    protected String table() {
        return "piece";
    }

    @Override
    protected String ordreDeTri() {
        return "ordre, id";
    }

    @Override
    protected PieceEntite lire(ResultSet ligne) throws SQLException {
        return new PieceEntite(ligne.getInt("id"), ligne.getString("nom"), ligne.getInt("ordre"));
    }

    @Override
    public int inserer(PieceEntite piece) throws SQLException {
        return insererAvecCle("INSERT INTO piece (nom, ordre) VALUES (?, ?)", piece.nom(), piece.ordre());
    }

    @Override
    public boolean modifier(PieceEntite piece) throws SQLException {
        return executer("UPDATE piece SET nom = ?, ordre = ? WHERE id = ?", piece.nom(), piece.ordre(), piece.id()) > 0;
    }

    /**
     * Cherche une pièce par son nom (sans tenir compte des majuscules).
     *
     * @param nom le nom
     * @return la pièce, si elle existe
     * @throws SQLException en cas d'erreur de la base
     */
    public Optional<PieceEntite> trouverParNom(String nom) throws SQLException {
        return lister("SELECT * FROM piece WHERE LOWER(nom) = LOWER(?)", nom).stream().findFirst();
    }
}
