package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * DAO de la table {@code appareil}. Le numéro d'un appareil n'est pas choisi par la base :
 * c'est celui de l'appareil dans l'application, pour que les commandes, conditions et relevés
 * qui le citent restent valables.
 */
public class AppareilDao extends DaoJdbc<AppareilEntite> {

    private static final String INSERTION = "INSERT INTO appareil (id, piece_id, type, nom, allume, energie_kwh, "
            + "niveau, consigne, verrouillee, mesure, detection, ordre) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public AppareilDao(Connection connexion) {
        super(connexion);
    }

    @Override
    protected String table() {
        return "appareil";
    }

    @Override
    protected String ordreDeTri() {
        return "piece_id, ordre, id";
    }

    @Override
    protected AppareilEntite lire(ResultSet ligne) throws SQLException {
        return new AppareilEntite(ligne.getInt("id"), ligne.getInt("piece_id"),
                enumeration(ligne, "type", TypeAppareil.class), ligne.getString("nom"), ligne.getBoolean("allume"),
                ligne.getDouble("energie_kwh"), entier(ligne, "niveau"), decimal(ligne, "consigne"),
                booleen(ligne, "verrouillee"), decimal(ligne, "mesure"), booleen(ligne, "detection"),
                ligne.getInt("ordre"));
    }

    @Override
    public int inserer(AppareilEntite a) throws SQLException {
        executer(INSERTION, valeurs(a));
        return a.id();
    }

    /**
     * Ajoute plusieurs appareils en un seul envoi à la base (traitement par lot).
     *
     * @param appareils les appareils
     * @throws SQLException en cas d'erreur de la base
     */
    public void insererTous(List<AppareilEntite> appareils) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(INSERTION)) {
            for (AppareilEntite a : appareils) {
                lier(requete, valeurs(a));
                requete.addBatch();
            }
            requete.executeBatch();
        }
    }

    @Override
    public boolean modifier(AppareilEntite a) throws SQLException {
        return executer("UPDATE appareil SET piece_id = ?, type = ?, nom = ?, allume = ?, energie_kwh = ?, niveau = ?, "
                + "consigne = ?, verrouillee = ?, mesure = ?, detection = ?, ordre = ? WHERE id = ?",
                a.pieceId(), a.type(), a.nom(), a.allume(), a.energieKwh(), a.niveau(), a.consigne(),
                a.verrouillee(), a.mesure(), a.detection(), a.ordre(), a.id()) > 0;
    }

    /**
     * Lit les appareils d'une pièce.
     *
     * @param pieceId le numéro de la pièce
     * @return ses appareils, dans l'ordre
     * @throws SQLException en cas d'erreur de la base
     */
    public List<AppareilEntite> trouverParPiece(int pieceId) throws SQLException {
        return lister("SELECT * FROM appareil WHERE piece_id = ? ORDER BY ordre, id", pieceId);
    }

    private static Object[] valeurs(AppareilEntite a) {
        return new Object[] {a.id(), a.pieceId(), a.type(), a.nom(), a.allume(), a.energieKwh(), a.niveau(),
            a.consigne(), a.verrouillee(), a.mesure(), a.detection(), a.ordre()};
    }
}
