package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/** DAO de la table {@code maison}, qui n'a qu'une ligne (numéro 1). */
public class MaisonDao {

    private static final int ID = 1;

    private final Connection connexion;

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public MaisonDao(Connection connexion) {
        this.connexion = Objects.requireNonNull(connexion, "La connexion est obligatoire");
    }

    /**
     * Lit la maison.
     *
     * @return la maison, ou {@link Optional#empty()} si la base est vide
     * @throws SQLException en cas d'erreur de la base
     */
    public Optional<MaisonEntite> lire() throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement("SELECT * FROM maison WHERE id = ?")) {
            requete.setInt(1, ID);
            try (ResultSet l = requete.executeQuery()) {
                if (!l.next()) {
                    return Optional.empty();
                }
                return Optional.of(new MaisonEntite(l.getString("nom"), l.getInt("version_format"),
                        DaoJdbc.dateHeure(l, "instant_simule"), DaoJdbc.dateHeure(l, "origine_historique"),
                        DaoJdbc.dateHeure(l, "enregistre_le"), l.getString("theme"), l.getString("langue"),
                        l.getString("tarif"), DaoJdbc.entier(l, "vitesse"), l.getString("mode_assistant")));
            }
        }
    }

    /**
     * Enregistre la maison (remplace la ligne existante).
     *
     * @param m la maison
     * @throws SQLException en cas d'erreur de la base
     */
    public void ecrire(MaisonEntite m) throws SQLException {
        supprimer();
        try (PreparedStatement requete = connexion.prepareStatement("INSERT INTO maison (id, nom, version_format, "
                + "instant_simule, origine_historique, enregistre_le, theme, langue, tarif, vitesse, mode_assistant) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            DaoJdbc.lier(requete, ID, m.nom(), m.versionFormat(), m.instantSimule(), m.origineHistorique(),
                    m.enregistreLe(), m.theme(), m.langue(), m.tarif(), m.vitesse(), m.modeAssistant());
            requete.executeUpdate();
        }
    }

    /**
     * Supprime la maison.
     *
     * @throws SQLException en cas d'erreur de la base
     */
    public void supprimer() throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement("DELETE FROM maison")) {
            requete.executeUpdate();
        }
    }
}
