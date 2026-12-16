package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

/** DAO de la table {@code scenario}. Ses commandes sont gérées par {@link CommandeDao}. */
public class ScenarioDao extends DaoJdbc<ScenarioEntite> {

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public ScenarioDao(Connection connexion) {
        super(connexion);
    }

    @Override
    protected String table() {
        return "scenario";
    }

    @Override
    protected String ordreDeTri() {
        return "ordre, id";
    }

    @Override
    protected ScenarioEntite lire(ResultSet ligne) throws SQLException {
        return new ScenarioEntite(ligne.getInt("id"), ligne.getString("nom"), heure(ligne, "heure"),
                booleen(ligne, "programme_actif"), ligne.getInt("ordre"));
    }

    @Override
    public int inserer(ScenarioEntite s) throws SQLException {
        return insererAvecCle("INSERT INTO scenario (nom, heure, programme_actif, ordre) VALUES (?, ?, ?, ?)",
                s.nom(), s.heure(), s.programmeActif(), s.ordre());
    }

    @Override
    public boolean modifier(ScenarioEntite s) throws SQLException {
        return executer("UPDATE scenario SET nom = ?, heure = ?, programme_actif = ?, ordre = ? WHERE id = ?",
                s.nom(), s.heure(), s.programmeActif(), s.ordre(), s.id()) > 0;
    }
}
