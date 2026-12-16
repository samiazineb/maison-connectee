package ma.projet.maisonconnectee.persistance.bd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.regle.Priorite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

/**
 * Les opérations CRUD des DAO, et les contraintes de la base (clés étrangères, unicité,
 * vérifications), sur une base H2 en mémoire en mode MySQL.
 */
class DaoTest {

    private Connection connexion;
    private PieceDao pieces;
    private AppareilDao appareils;
    private ScenarioDao scenarios;
    private RegleDao regles;
    private CommandeDao commandes;

    @BeforeEach
    void ouvrir(TestInfo info) throws SQLException {
        BaseDeDonnees base = nouvelleBase("dao_" + info.getTestMethod().orElseThrow().getName());
        base.initialiser();
        connexion = base.ouvrir();
        pieces = new PieceDao(connexion);
        appareils = new AppareilDao(connexion);
        scenarios = new ScenarioDao(connexion);
        regles = new RegleDao(connexion);
        commandes = new CommandeDao(connexion);
    }

    /** La base utilisée par chaque test : H2 en mémoire ici ; redéfinie pour MySQL. */
    protected BaseDeDonnees nouvelleBase(String nom) {
        return BaseDeDonnees.enMemoire(nom);
    }

    @AfterEach
    void fermer() throws SQLException {
        connexion.close();
    }

    private static AppareilEntite lampe(int id, int pieceId, String nom) {
        return new AppareilEntite(id, pieceId, TypeAppareil.LAMPE, nom, false, 0, null, null, null, null, null, 0);
    }

    @Test
    @DisplayName("CRUD complet sur les pièces")
    void crudPieces() throws SQLException {
        int salon = pieces.inserer(new PieceEntite(0, "Salon", 0));
        int cuisine = pieces.inserer(new PieceEntite(0, "Cuisine", 1));
        assertEquals(2, pieces.compter());
        assertEquals(List.of("Salon", "Cuisine"), pieces.trouverTous().stream().map(PieceEntite::nom).toList());
        assertEquals("Cuisine", pieces.trouverParId(cuisine).orElseThrow().nom());
        assertEquals(salon, pieces.trouverParNom("salon").orElseThrow().id(), "sans tenir compte des majuscules");

        assertTrue(pieces.modifier(new PieceEntite(salon, "Séjour", 0)));
        assertEquals("Séjour", pieces.trouverParId(salon).orElseThrow().nom());

        assertTrue(pieces.supprimer(cuisine));
        assertFalse(pieces.supprimer(cuisine), "déjà supprimée");
        assertTrue(pieces.trouverParId(cuisine).isEmpty());
    }

    @Test
    @DisplayName("Deux pièces ne peuvent pas avoir le même nom")
    void nomDePieceUnique() throws SQLException {
        pieces.inserer(new PieceEntite(0, "Salon", 0));
        assertThrows(SQLException.class, () -> pieces.inserer(new PieceEntite(0, "Salon", 1)));
    }

    @Test
    @DisplayName("CRUD complet sur les appareils, y compris les colonnes facultatives")
    void crudAppareils() throws SQLException {
        int salon = pieces.inserer(new PieceEntite(0, "Salon", 0));
        appareils.inserer(lampe(1, salon, "Plafonnier"));
        appareils.inserer(new AppareilEntite(2, salon, TypeAppareil.THERMOSTAT, "Thermostat", true, 1.5, null, 21.5,
                null, null, null, 1));
        AppareilEntite thermostat = appareils.trouverParId(2).orElseThrow();
        assertEquals(21.5, thermostat.consigne());
        assertEquals(null, thermostat.niveau(), "NULL reste null");
        assertEquals(2, appareils.trouverParPiece(salon).size());

        assertTrue(appareils.modifier(new AppareilEntite(1, salon, TypeAppareil.LAMPE, "Plafonnier", true, 0.2, null,
                null, null, null, null, 0)));
        assertTrue(appareils.trouverParId(1).orElseThrow().allume());
        assertTrue(appareils.supprimer(1));
        assertEquals(1, appareils.compter());
    }

    @Test
    @DisplayName("Supprimer une pièce supprime ses appareils (ON DELETE CASCADE)")
    void cascadePieceAppareils() throws SQLException {
        int salon = pieces.inserer(new PieceEntite(0, "Salon", 0));
        appareils.insererTous(List.of(lampe(1, salon, "A"), lampe(2, salon, "B")));
        pieces.supprimer(salon);
        assertEquals(0, appareils.compter());
    }

    @Test
    @DisplayName("Un appareil doit être dans une pièce qui existe (clé étrangère)")
    void cleEtrangere() {
        assertThrows(SQLException.class, () -> appareils.inserer(lampe(1, 999, "Orpheline")));
    }

    @Test
    @DisplayName("La base refuse un niveau hors de 0–100 % et une énergie négative (CHECK)")
    void verifications() throws SQLException {
        int salon = pieces.inserer(new PieceEntite(0, "Salon", 0));
        assertThrows(SQLException.class, () -> appareils.inserer(new AppareilEntite(1, salon,
                TypeAppareil.LAMPE_VARIABLE, "Lampe", true, 0, 150, null, null, null, null, 0)));
        assertThrows(SQLException.class, () -> appareils.inserer(new AppareilEntite(2, salon,
                TypeAppareil.LAMPE, "Lampe", true, -1, null, null, null, null, null, 0)));
    }

    @Test
    @DisplayName("CRUD des scénarios et de leurs commandes ; supprimer le scénario supprime ses commandes")
    void scenariosEtCommandes() throws SQLException {
        int salon = pieces.inserer(new PieceEntite(0, "Salon", 0));
        appareils.inserer(lampe(1, salon, "Plafonnier"));
        int soir = scenarios.inserer(new ScenarioEntite(0, "Soirée", LocalTime.of(20, 30), true, 0));
        commandes.inserer(new CommandeEntite(0, soir, null, 0, CommandeEntite.Type.APPAREIL, 1, null,
                Operation.ALLUMER, null, null, null));
        commandes.inserer(new CommandeEntite(0, soir, null, 1, CommandeEntite.Type.ZONE, null, salon,
                Operation.ETEINDRE, null, null, List.of(TypeAppareil.LAMPE, TypeAppareil.PRISE)));

        assertEquals(LocalTime.of(20, 30), scenarios.trouverParId(soir).orElseThrow().heure());
        List<CommandeEntite> lues = commandes.trouverParScenario(soir);
        assertEquals(2, lues.size());
        assertEquals(List.of(TypeAppareil.LAMPE, TypeAppareil.PRISE), lues.get(1).types());

        CommandeEntite zone = lues.get(1);
        commandes.modifier(new CommandeEntite(zone.id(), soir, null, 1, CommandeEntite.Type.ZONE, null, null,
                Operation.ETEINDRE, null, null, List.of(TypeAppareil.LAMPE)));
        assertEquals(List.of(TypeAppareil.LAMPE), commandes.trouverParId(zone.id()).orElseThrow().types());

        assertTrue(scenarios.modifier(new ScenarioEntite(soir, "Soirée film", null, null, 0)));
        assertEquals("Soirée film", scenarios.trouverParId(soir).orElseThrow().nom());
        scenarios.supprimer(soir);
        assertEquals(0, commandes.compter(), "cascade vers les commandes");
    }

    @Test
    @DisplayName("Un appareil cité par une commande ne peut pas être supprimé en douce")
    void appareilProtege() throws SQLException {
        int salon = pieces.inserer(new PieceEntite(0, "Salon", 0));
        appareils.inserer(lampe(1, salon, "Plafonnier"));
        int soir = scenarios.inserer(new ScenarioEntite(0, "Soirée", null, null, 0));
        commandes.inserer(new CommandeEntite(0, soir, null, 0, CommandeEntite.Type.APPAREIL, 1, null,
                Operation.ALLUMER, null, null, null));
        assertThrows(SQLException.class, () -> appareils.supprimer(1));
    }

    @Test
    @DisplayName("CRUD des règles ; leur commande et leurs conditions suivent")
    void reglesConditions() throws SQLException {
        int salon = pieces.inserer(new PieceEntite(0, "Salon", 0));
        appareils.inserer(lampe(1, salon, "Plafonnier"));
        int id = regles.inserer(new RegleEntite(0, "Veilleuse", Priorite.HAUTE, 300, true, 2,
                LocalDateTime.of(2026, 12, 7, 23, 12, 30), 0));
        ConditionDao conditions = new ConditionDao(connexion);
        int et = conditions.inserer(new ConditionEntite(0, id, null, 0, ConditionEntite.Type.ET, null, null, null,
                null, null, null, null, null));
        conditions.inserer(new ConditionEntite(0, id, et, 0, ConditionEntite.Type.HEURE, null, null, null, null, null,
                LocalTime.of(22, 0), LocalTime.of(6, 0), null));
        commandes.inserer(new CommandeEntite(0, null, id, 0, CommandeEntite.Type.APPAREIL, 1, null, Operation.ALLUMER,
                null, null, null));

        RegleEntite lue = regles.trouverParId(id).orElseThrow();
        assertEquals(Priorite.HAUTE, lue.priorite());
        assertEquals(LocalDateTime.of(2026, 12, 7, 23, 12, 30), lue.dernierDeclenchement());
        assertEquals(2, conditions.trouverParRegle(id).size());
        assertTrue(commandes.trouverParRegle(id).isPresent());

        assertTrue(regles.modifier(new RegleEntite(id, "Veilleuse", Priorite.BASSE, 0, false, 0, null, 0)));
        assertEquals(Priorite.BASSE, regles.trouverParId(id).orElseThrow().priorite());
        regles.supprimer(id);
        assertEquals(0, conditions.compter());
        assertEquals(0, commandes.compter());
    }

    @Test
    @DisplayName("Une commande appartient à un scénario OU à une règle")
    void proprietaireUnique() {
        assertThrows(IllegalArgumentException.class, () -> new CommandeEntite(0, null, null, 0,
                CommandeEntite.Type.APPAREIL, 1, null, Operation.ALLUMER, null, null, null));
    }

    @Test
    @DisplayName("Le script SQL se découpe en instructions, sans les commentaires")
    void decoupageDuScript() {
        List<String> sql = BaseDeDonnees.instructions("-- commentaire\nCREATE TABLE a (x INT);\n\n"
                + "CREATE TABLE b (\n  y INT -- fin de ligne\n);\n");
        assertEquals(2, sql.size());
        assertTrue(sql.get(0).startsWith("CREATE TABLE a"));
        assertFalse(sql.get(1).endsWith(";"));
    }
}
