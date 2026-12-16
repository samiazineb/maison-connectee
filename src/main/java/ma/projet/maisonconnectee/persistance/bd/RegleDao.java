package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

import ma.projet.maisonconnectee.regle.Priorite;

/**
 * DAO de la table {@code regle}. Sa condition est gérée par {@link ConditionDao}, sa commande
 * par {@link CommandeDao} ; supprimer une règle supprime aussi les deux (ON DELETE CASCADE).
 */
public class RegleDao extends DaoJdbc<RegleEntite> {

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public RegleDao(Connection connexion) {
        super(connexion);
    }

    @Override
    protected String table() {
        return "regle";
    }

    @Override
    protected String ordreDeTri() {
        return "ordre, id";
    }

    @Override
    protected RegleEntite lire(ResultSet ligne) throws SQLException {
        return new RegleEntite(ligne.getInt("id"), ligne.getString("nom"),
                enumeration(ligne, "priorite", Priorite.class), ligne.getLong("anti_rebond_secondes"),
                ligne.getBoolean("active"), ligne.getInt("declenchements"),
                dateHeure(ligne, "dernier_declenchement"), ligne.getInt("ordre"));
    }

    @Override
    public int inserer(RegleEntite r) throws SQLException {
        return insererAvecCle("INSERT INTO regle (nom, priorite, anti_rebond_secondes, active, declenchements, "
                + "dernier_declenchement, ordre) VALUES (?, ?, ?, ?, ?, ?, ?)", r.nom(), r.priorite(),
                r.antiRebondSecondes(), r.active(), r.declenchements(), r.dernierDeclenchement(), r.ordre());
    }

    @Override
    public boolean modifier(RegleEntite r) throws SQLException {
        return executer("UPDATE regle SET nom = ?, priorite = ?, anti_rebond_secondes = ?, active = ?, "
                + "declenchements = ?, dernier_declenchement = ?, ordre = ? WHERE id = ?", r.nom(), r.priorite(),
                r.antiRebondSecondes(), r.active(), r.declenchements(), r.dernierDeclenchement(), r.ordre(),
                r.id()) > 0;
    }
}
