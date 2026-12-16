package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;

/**
 * DAO de la table {@code commande}, et de {@code commande_type} (les types d'appareils
 * visés par une commande de zone, une ligne par type).
 */
public class CommandeDao extends DaoJdbc<CommandeEntite> {

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    public CommandeDao(Connection connexion) {
        super(connexion);
    }

    @Override
    protected String table() {
        return "commande";
    }

    @Override
    protected String ordreDeTri() {
        return "ordre, id";
    }

    // Les types sont lus à part (autre table) : voir avecTypes().
    @Override
    protected CommandeEntite lire(ResultSet ligne) throws SQLException {
        return new CommandeEntite(ligne.getInt("id"), entier(ligne, "scenario_id"), entier(ligne, "regle_id"),
                ligne.getInt("ordre"), enumeration(ligne, "type", CommandeEntite.Type.class),
                entier(ligne, "appareil_id"), entier(ligne, "piece_id"),
                enumeration(ligne, "operation", Operation.class), decimal(ligne, "valeur"),
                entier(ligne, "scenario_cible_id"), List.of());
    }

    @Override
    public List<CommandeEntite> trouverTous() throws SQLException {
        return avecTypes(super.trouverTous());
    }

    @Override
    public Optional<CommandeEntite> trouverParId(int id) throws SQLException {
        Optional<CommandeEntite> trouvee = super.trouverParId(id);
        return trouvee.isEmpty() ? trouvee : Optional.of(avecTypes(List.of(trouvee.get())).get(0));
    }

    /**
     * Lit les commandes d'un scénario.
     *
     * @param scenarioId le numéro du scénario
     * @return ses commandes, dans l'ordre d'exécution
     * @throws SQLException en cas d'erreur de la base
     */
    public List<CommandeEntite> trouverParScenario(int scenarioId) throws SQLException {
        return avecTypes(lister("SELECT * FROM commande WHERE scenario_id = ? ORDER BY ordre, id", scenarioId));
    }

    /**
     * Lit la commande d'une règle.
     *
     * @param regleId le numéro de la règle
     * @return sa commande, si elle existe
     * @throws SQLException en cas d'erreur de la base
     */
    public Optional<CommandeEntite> trouverParRegle(int regleId) throws SQLException {
        return avecTypes(lister("SELECT * FROM commande WHERE regle_id = ? ORDER BY ordre, id", regleId))
                .stream().findFirst();
    }

    @Override
    public int inserer(CommandeEntite c) throws SQLException {
        int id = insererAvecCle("INSERT INTO commande (scenario_id, regle_id, ordre, type, appareil_id, piece_id, "
                + "operation, valeur, scenario_cible_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", c.scenarioId(),
                c.regleId(), c.ordre(), c.type(), c.appareilId(), c.pieceId(), c.operation(), c.valeur(),
                c.scenarioCibleId());
        insererTypes(id, c.types());
        return id;
    }

    @Override
    public boolean modifier(CommandeEntite c) throws SQLException {
        boolean modifiee = executer("UPDATE commande SET scenario_id = ?, regle_id = ?, ordre = ?, type = ?, "
                + "appareil_id = ?, piece_id = ?, operation = ?, valeur = ?, scenario_cible_id = ? WHERE id = ?",
                c.scenarioId(), c.regleId(), c.ordre(), c.type(), c.appareilId(), c.pieceId(), c.operation(),
                c.valeur(), c.scenarioCibleId(), c.id()) > 0;
        if (modifiee) {
            executer("DELETE FROM commande_type WHERE commande_id = ?", c.id());
            insererTypes(c.id(), c.types());
        }
        return modifiee;
    }

    private void insererTypes(int commandeId, List<TypeAppareil> types) throws SQLException {
        if (types.isEmpty()) {
            return;
        }
        try (PreparedStatement requete = connexion.prepareStatement(
                "INSERT INTO commande_type (commande_id, type, ordre) VALUES (?, ?, ?)")) {
            for (int i = 0; i < types.size(); i++) {
                lier(requete, commandeId, types.get(i), i);
                requete.addBatch();
            }
            requete.executeBatch();
        }
    }

    // Complète les commandes avec leurs types, lus en une seule requête.
    private List<CommandeEntite> avecTypes(List<CommandeEntite> commandes) throws SQLException {
        if (commandes.stream().noneMatch(c -> c.type() == CommandeEntite.Type.ZONE)) {
            return commandes;
        }
        Map<Integer, List<TypeAppareil>> parCommande = new HashMap<>();
        try (PreparedStatement requete = connexion.prepareStatement(
                "SELECT commande_id, type FROM commande_type ORDER BY commande_id, ordre");
             ResultSet ligne = requete.executeQuery()) {
            while (ligne.next()) {
                parCommande.computeIfAbsent(ligne.getInt("commande_id"), k -> new ArrayList<>())
                        .add(enumeration(ligne, "type", TypeAppareil.class));
            }
        }
        return commandes.stream().map(c -> new CommandeEntite(c.id(), c.scenarioId(), c.regleId(), c.ordre(), c.type(),
                c.appareilId(), c.pieceId(), c.operation(), c.valeur(), c.scenarioCibleId(),
                parCommande.getOrDefault(c.id(), List.of()))).toList();
    }
}
