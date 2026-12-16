package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * DAO de la table {@code releve_consommation}. Sa clé est double (créneau, appareil) : ce
 * n'est donc pas un {@link Dao} à numéro. Les relevés sont nombreux (un par appareil toutes
 * les 5 minutes simulées) : ils sont écrits par lots.
 */
public class ReleveDao {

    private static final int TAILLE_LOT = 1000;

    private final Connection connexion;

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public ReleveDao(Connection connexion) {
        this.connexion = Objects.requireNonNull(connexion, "La connexion est obligatoire");
    }

    /**
     * Ajoute des relevés, par lots de 1000.
     *
     * @param releves les relevés
     * @throws SQLException en cas d'erreur de la base
     */
    public void insererTous(List<ReleveEntite> releves) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(
                "INSERT INTO releve_consommation (debut, appareil_id, energie_kwh) VALUES (?, ?, ?)")) {
            int enAttente = 0;
            for (ReleveEntite r : releves) {
                DaoJdbc.lier(requete, r.debut(), r.appareilId(), r.energieKwh());
                requete.addBatch();
                if (++enAttente == TAILLE_LOT) {
                    requete.executeBatch();
                    enAttente = 0;
                }
            }
            if (enAttente > 0) {
                requete.executeBatch();
            }
        }
    }

    /**
     * Lit tous les relevés, par créneau puis par appareil.
     *
     * @return les relevés
     * @throws SQLException en cas d'erreur de la base
     */
    public List<ReleveEntite> trouverTous() throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(
                "SELECT debut, appareil_id, energie_kwh FROM releve_consommation ORDER BY debut, appareil_id");
             ResultSet ligne = requete.executeQuery()) {
            List<ReleveEntite> releves = new ArrayList<>();
            while (ligne.next()) {
                releves.add(new ReleveEntite(ligne.getObject("debut", LocalDateTime.class), ligne.getInt("appareil_id"),
                        ligne.getDouble("energie_kwh")));
            }
            return releves;
        }
    }

    /**
     * Calcule l'énergie totale consommée entre deux instants, directement en SQL.
     *
     * @param debut le début (inclus)
     * @param fin   la fin (exclue)
     * @return l'énergie en kWh
     * @throws SQLException en cas d'erreur de la base
     */
    public double energieTotale(LocalDateTime debut, LocalDateTime fin) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(
                "SELECT COALESCE(SUM(energie_kwh), 0) FROM releve_consommation WHERE debut >= ? AND debut < ?")) {
            DaoJdbc.lier(requete, debut, fin);
            try (ResultSet ligne = requete.executeQuery()) {
                ligne.next();
                return ligne.getDouble(1);
            }
        }
    }

    /**
     * Compte les relevés.
     *
     * @return le nombre de lignes
     * @throws SQLException en cas d'erreur de la base
     */
    public int compter() throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement("SELECT COUNT(*) FROM releve_consommation");
             ResultSet ligne = requete.executeQuery()) {
            ligne.next();
            return ligne.getInt(1);
        }
    }

    /**
     * Supprime tous les relevés.
     *
     * @return le nombre de lignes supprimées
     * @throws SQLException en cas d'erreur de la base
     */
    public int supprimerTout() throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement("DELETE FROM releve_consommation")) {
            return requete.executeUpdate();
        }
    }
}
