package ma.projet.maisonconnectee.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.simulation.EventBus;

/** Le « U » du CRUD des scénarios : modifier un scénario existant. */
class ScenarioModificationTest {

    private GestionnaireScenarios gestionnaire;
    private Lampe lampe;
    private Lampe autre;
    private Scenario soir;

    @BeforeEach
    void preparer() {
        gestionnaire = new GestionnaireScenarios(new EventBus());
        Piece salon = new Piece("Salon");
        lampe = salon.ajouter(new Lampe("Lampe"));
        autre = salon.ajouter(new Lampe("Autre"));
        soir = gestionnaire.ajouter(new Scenario("Soir").ajouter(new ActionAppareil(lampe, Operation.ALLUMER)));
        gestionnaire.ajouter(new Scenario("Matin").ajouter(new ActionAppareil(lampe, Operation.ETEINDRE)));
    }

    @Test
    @DisplayName("Le scénario prend le nom, les actions et la programmation du modèle")
    void modifier() {
        Scenario modele = new Scenario("Soirée")
                .ajouter(new ActionAppareil(lampe, Operation.ETEINDRE))
                .ajouter(new ActionAppareil(autre, Operation.ALLUMER));
        modele.setProgrammation(new Programmation(LocalTime.of(20, 30), true));

        gestionnaire.modifier(soir, modele);

        assertSame(soir, gestionnaire.trouver("Soirée").orElseThrow(), "le même objet, renommé");
        assertEquals(2, soir.getActions().size());
        assertEquals(LocalTime.of(20, 30), soir.getProgrammation().orElseThrow().heure());
        assertEquals(2, gestionnaire.getScenarios().size());

        soir.lancer();
        assertTrue(autre.estAllume());
    }

    @Test
    @DisplayName("Refus : nom d'un autre scénario, aucune action, scénario inconnu")
    void refus() {
        Scenario doublon = new Scenario("matin").ajouter(new ActionAppareil(lampe, Operation.ALLUMER));
        assertThrows(IllegalArgumentException.class, () -> gestionnaire.modifier(soir, doublon));
        assertThrows(IllegalArgumentException.class, () -> gestionnaire.modifier(soir, new Scenario("Vide")));
        Scenario inconnu = new Scenario("Inconnu");
        assertThrows(IllegalArgumentException.class, () -> gestionnaire.modifier(inconnu, doublon));
        assertEquals("Soir", soir.getNom(), "rien n'a changé");

        // Garder son propre nom est permis.
        gestionnaire.modifier(soir, new Scenario("Soir").ajouter(new ActionAppareil(autre, Operation.ALLUMER)));
        assertEquals(1, soir.getActions().size());
    }
}
