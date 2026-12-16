package ma.projet.maisonconnectee.persistance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.LampeVariable;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.persistance.bd.AppareilDao;
import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.persistance.bd.CommandeDao;
import ma.projet.maisonconnectee.persistance.bd.ConditionDao;
import ma.projet.maisonconnectee.persistance.bd.PieceDao;
import ma.projet.maisonconnectee.persistance.bd.RegleDao;
import ma.projet.maisonconnectee.persistance.bd.ReleveDao;
import ma.projet.maisonconnectee.persistance.bd.ScenarioDao;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.ReglesDemo;
import ma.projet.maisonconnectee.scenario.Scenario;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.simulation.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

/**
 * Sauvegarde de toute la maison dans une base de données (H2 en mémoire, en mode MySQL).
 *
 * <p>Le test le plus fort : l'état relu depuis la base doit être <b>égal</b> à l'état
 * enregistré (les records se comparent champ par champ, en profondeur).
 */
class DepotBaseDeDonneesTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 7, 7, 0);
    private static final EtatSauvegarde.Preferences PREFERENCES =
            new EtatSauvegarde.Preferences("CLAIR", "ar", "Heures pleines / creuses", 600, "LOCAL");

    private BaseDeDonnees base;
    private Maison maison;
    private List<Scenario> scenarios;
    private List<Regle> regles;
    private HistoriqueConsommation historique;

    @BeforeEach
    void preparer(TestInfo info) {
        base = nouvelleBase("depot_" + info.getTestMethod().orElseThrow().getName());
        maison = MaisonDemo.creer();
        scenarios = ScenariosDemo.creer(maison);
        regles = ReglesDemo.creer(maison);
        historique = new HistoriqueConsommation(maison, new EventBus(), DEBUT);
        maison.getAppareils(Lampe.class).get(0).allumer();
        LampeVariable variable = maison.getAppareils(LampeVariable.class).get(0);
        variable.allumer();
        variable.setNiveau(35);
        maison.getAppareils(Serrure.class).forEach(Serrure::deverrouiller);
        regles.get(0).setActive(false);
        regles.get(1).restaurerStatistiques(3, DEBUT.plusHours(2));
        for (int minutes = 5; minutes <= 180; minutes += 5) {
            maison.getAppareils(Lampe.class).get(0).ajouterEnergie(0.005);
            maison.getAppareils(LampeVariable.class).get(0).ajouterEnergie(0.002);
            historique.enregistrer(DEBUT.plusMinutes(minutes));
        }
    }

    /** La base utilisée par chaque test : H2 en mémoire ici ; redéfinie pour MySQL. */
    protected BaseDeDonnees nouvelleBase(String nom) {
        return BaseDeDonnees.enMemoire(nom);
    }

    private EtatSauvegarde capturer() {
        return ConvertisseurEtat.capturer(maison, scenarios, regles, historique, DEBUT.plusHours(3), PREFERENCES);
    }

    @Test
    @DisplayName("La base vide ne contient pas de maison")
    void baseVide() {
        assertTrue(new DepotBaseDeDonnees(base).charger().isEmpty());
    }

    @Test
    @DisplayName("L'état relu de la base est exactement l'état enregistré")
    void allerRetourExact() {
        EtatSauvegarde avant = capturer();
        new DepotBaseDeDonnees(base).sauvegarder(avant);
        EtatSauvegarde apres = new DepotBaseDeDonnees(base).charger().orElseThrow();
        assertEquals(avant.pieces(), apres.pieces(), "pièces et appareils");
        assertEquals(avant.scenarios(), apres.scenarios(), "scénarios et leurs commandes");
        assertEquals(avant.regles(), apres.regles(), "règles, conditions et commandes");
        assertEquals(avant.historique(), apres.historique(), "historique de consommation");
        assertEquals(avant, apres, "tout l'état");
    }

    @Test
    @DisplayName("Les tables contiennent bien une ligne par pièce, appareil, scénario, règle")
    void lignesDansLesTables() throws SQLException {
        EtatSauvegarde etat = capturer();
        new DepotBaseDeDonnees(base).sauvegarder(etat);
        try (Connection c = base.ouvrir()) {
            assertEquals(maison.getPieces().size(), new PieceDao(c).compter());
            assertEquals(maison.getAppareils().size(), new AppareilDao(c).compter());
            assertEquals(scenarios.size(), new ScenarioDao(c).compter());
            assertEquals(regles.size(), new RegleDao(c).compter());
            int actions = scenarios.stream().mapToInt(s -> s.getActions().size()).sum();
            assertEquals(actions + regles.size(), new CommandeDao(c).compter(), "commandes des scénarios + des règles");
            assertTrue(new ConditionDao(c).compter() >= regles.size(), "au moins une condition par règle");
            int releves = etat.historique().stream().mapToInt(cr -> cr.energies().size()).sum();
            assertEquals(releves, new ReleveDao(c).compter());
            assertEquals(historique.energie(DEBUT, DEBUT.plusHours(3)),
                    new ReleveDao(c).energieTotale(DEBUT, DEBUT.plusHours(3)), 1e-9, "somme calculée en SQL");
        }
    }

    @Test
    @DisplayName("La maison reconstruite depuis la base retrouve ses appareils et leur état")
    void maisonReconstruite() {
        new DepotBaseDeDonnees(base).sauvegarder(capturer());
        ConvertisseurEtat.Restauration r = ConvertisseurEtat.restaurer(
                new DepotBaseDeDonnees(base).charger().orElseThrow());
        assertTrue(r.avertissements().isEmpty(), () -> "avertissements : " + r.avertissements());
        Map<String, Appareil> avant = maison.getAppareils().stream()
                .collect(Collectors.toMap(Appareil::getNom, Function.identity()));
        r.maison().getAppareils().forEach(a -> {
            assertEquals(avant.get(a.getNom()).getEtat(), a.getEtat(), a.getNom());
            assertEquals(avant.get(a.getNom()).getDetails(), a.getDetails(), a.getNom());
        });
        assertEquals(35, r.maison().getAppareils(LampeVariable.class).get(0).getNiveau());
        assertEquals(PREFERENCES, r.preferences());
    }

    @Test
    @DisplayName("Sauvegarder deux fois remplace l'état (pas de doublons)")
    void sauvegardesSuccessives() throws SQLException {
        DepotBaseDeDonnees depot = new DepotBaseDeDonnees(base);
        depot.sauvegarder(capturer());
        maison.getAppareils(Lampe.class).forEach(Lampe::eteindre);
        depot.sauvegarder(capturer());
        try (Connection c = base.ouvrir()) {
            assertEquals(maison.getAppareils().size(), new AppareilDao(c).compter());
        }
        assertEquals(capturer().pieces(), depot.charger().orElseThrow().pieces());
    }

    @Test
    @DisplayName("Une sauvegarde qui échoue est annulée : l'ancienne reste intacte (transaction)")
    void transactionAnnulee() {
        DepotBaseDeDonnees depot = new DepotBaseDeDonnees(base);
        EtatSauvegarde bon = capturer();
        depot.sauvegarder(bon);
        // Un scénario qui lance un scénario inexistant : l'écriture échoue en cours de route
        List<EtatSauvegarde.ScenarioSauve> abimes = new java.util.ArrayList<>(bon.scenarios());
        abimes.add(new EtatSauvegarde.ScenarioSauve("Cassé", List.of(new ActionSauvee.LancerScenario("Inconnu")),
                null, null));
        EtatSauvegarde mauvais = new EtatSauvegarde(bon.version(), bon.enregistreLe(), bon.instant(),
                bon.preferences(), bon.nomMaison(), bon.pieces(), abimes, bon.regles(), bon.origineHistorique(),
                bon.historique());
        assertThrows(PersistanceException.class, () -> depot.sauvegarder(mauvais));
        assertEquals(bon, depot.charger().orElseThrow(), "rollback : la base n'a pas changé");
    }

    @Test
    @DisplayName("Le script sql/donnees-demo.sql se charge et donne une maison complète, sans avertissement")
    void scriptDeDemonstration() throws Exception {
        new DepotBaseDeDonnees(base).sauvegarder(capturer()); // le script doit remplacer l'existant
        base.executerScript(java.nio.file.Files.readString(java.nio.file.Path.of("sql", "donnees-demo.sql")));
        EtatSauvegarde etat = new DepotBaseDeDonnees(base).charger().orElseThrow();
        assertEquals("Maison de démonstration", etat.nomMaison());
        assertEquals(8, etat.pieces().size());
        assertEquals(4, etat.scenarios().size());
        assertEquals(5, etat.regles().size());
        assertTrue(etat.historique().size() > 500, "plus de 2 jours de créneaux de 5 minutes");
        ConvertisseurEtat.Restauration r = ConvertisseurEtat.restaurer(etat);
        assertTrue(r.avertissements().isEmpty(), () -> "avertissements : " + r.avertissements());
        assertEquals(37, r.maison().getAppareils().size());
    }

    @Test
    @DisplayName("Effacer vide la base")
    void effacer() {
        DepotBaseDeDonnees depot = new DepotBaseDeDonnees(base);
        depot.sauvegarder(capturer());
        depot.effacer();
        assertTrue(depot.charger().isEmpty());
    }

    @Test
    @DisplayName("Une base injoignable donne une erreur claire")
    void baseInjoignable() {
        BaseDeDonnees absente = new BaseDeDonnees("jdbc:mysql://localhost:1/inexistante?connectTimeout=500", "x", "y");
        PersistanceException e = assertThrows(PersistanceException.class,
                () -> new DepotBaseDeDonnees(absente).charger());
        assertTrue(e.getMessage().contains("MySQL"), e.getMessage());
    }
}
