package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.regle.condition.Comparateur;

/** DAO de la table {@code condition_regle} (les nœuds de l'arbre des conditions). */
public class ConditionDao extends DaoJdbc<ConditionEntite> {

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public ConditionDao(Connection connexion) {
        super(connexion);
    }

    @Override
    protected String table() {
        return "condition_regle";
    }

    @Override
    protected String ordreDeTri() {
        return "regle_id, ordre, id";
    }

    @Override
    protected ConditionEntite lire(ResultSet ligne) throws SQLException {
        return new ConditionEntite(ligne.getInt("id"), ligne.getInt("regle_id"), entier(ligne, "parent_id"),
                ligne.getInt("ordre"), enumeration(ligne, "type", ConditionEntite.Type.class),
                entier(ligne, "appareil_id"), enumeration(ligne, "comparateur", Comparateur.class),
                decimal(ligne, "seuil"), booleen(ligne, "attendue"), enumeration(ligne, "etat", EtatAppareil.class),
                heure(ligne, "heure_debut"), heure(ligne, "heure_fin"), entierLong(ligne, "secondes"));
    }

    @Override
    public int inserer(ConditionEntite c) throws SQLException {
        return insererAvecCle("INSERT INTO condition_regle (regle_id, parent_id, ordre, type, appareil_id, comparateur, "
                + "seuil, attendue, etat, heure_debut, heure_fin, secondes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                c.regleId(), c.parentId(), c.ordre(), c.type(), c.appareilId(), c.comparateur(), c.seuil(),
                c.attendue(), c.etat(), c.heureDebut(), c.heureFin(), c.secondes());
    }

    @Override
    public boolean modifier(ConditionEntite c) throws SQLException {
        return executer("UPDATE condition_regle SET regle_id = ?, parent_id = ?, ordre = ?, type = ?, appareil_id = ?, "
                + "comparateur = ?, seuil = ?, attendue = ?, etat = ?, heure_debut = ?, heure_fin = ?, secondes = ? "
                + "WHERE id = ?", c.regleId(), c.parentId(), c.ordre(), c.type(), c.appareilId(), c.comparateur(),
                c.seuil(), c.attendue(), c.etat(), c.heureDebut(), c.heureFin(), c.secondes(), c.id()) > 0;
    }

    /**
     * Lit tous les nœuds des conditions d'une règle.
     *
     * @param regleId le numéro de la règle
     * @return les nœuds, triés par position
     * @throws SQLException en cas d'erreur de la base
     */
    public List<ConditionEntite> trouverParRegle(int regleId) throws SQLException {
        return lister("SELECT * FROM condition_regle WHERE regle_id = ? ORDER BY ordre, id", regleId);
    }
}
