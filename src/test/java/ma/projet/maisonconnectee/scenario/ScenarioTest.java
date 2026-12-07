package ma.projet.maisonconnectee.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.simulation.EventBus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** T10.1 : les scénarios (patron Commande / Composite), avec des actions simulées par Mockito. */
@ExtendWith(MockitoExtension.class)
class ScenarioTest {

    @Mock
    private Action premiere;
    @Mock
    private Action enPanne;
    @Mock
    private Action derniere;
    @Mock
    private EventBus bus;

    @Test
    @DisplayName("Les actions s'exécutent dans l'ordre, et une erreur n'arrête pas les suivantes")
    void ordreEtErreurs() {
        doThrow(new IllegalStateException("débranché")).when(enPanne).executer();
        when(enPanne.decrire()).thenReturn("Allumer la prise");
        Scenario scenario = new Scenario("Test").ajouter(premiere).ajouter(enPanne).ajouter(derniere);

        ResultatExecution resultat = scenario.lancer();

        InOrder ordre = inOrder(premiere, enPanne, derniere);
        ordre.verify(premiere).executer();
        ordre.verify(enPanne).executer();
        ordre.verify(derniere).executer();
        assertEquals(2, resultat.reussies());
        assertFalse(resultat.succes());
        assertEquals("Allumer la prise : débranché", resultat.erreurs().get(0));
    }

    @Test
    @DisplayName("Activer un scénario l'annonce sur le bus")
    void annonceSurLeBus() {
        GestionnaireScenarios gestionnaire = new GestionnaireScenarios(bus);
        Scenario scenario = gestionnaire.ajouter(new Scenario("Vide").ajouter(premiere));
        LocalDateTime instant = LocalDateTime.of(2026, 12, 7, 23, 0);

        ResultatExecution resultat = gestionnaire.activer(scenario, instant, true);

        assertTrue(resultat.succes());
        ArgumentCaptor<ScenarioExecuteEvenement> annonce = ArgumentCaptor.forClass(ScenarioExecuteEvenement.class);
        verify(bus).publier(annonce.capture());
        assertSame(scenario, annonce.getValue().scenario());
        assertTrue(annonce.getValue().automatique());
    }

    @Test
    @DisplayName("« Bonne nuit » éteint les lampes, ferme les volets et verrouille la porte")
    void bonneNuit() {
        Maison maison = MaisonDemo.creer();
        maison.getAppareils(Lampe.class).forEach(Lampe::allumer);
        maison.getAppareils(Volet.class).forEach(Volet::ouvrir);
        Scenario bonneNuit = ScenariosDemo.creer(maison).stream()
                .filter(s -> s.getNom().equals("Bonne nuit")).findFirst().orElseThrow();

        assertTrue(bonneNuit.lancer().succes());

        assertTrue(maison.getAppareils(Lampe.class).stream().noneMatch(Lampe::estAllume));
        assertTrue(maison.getAppareils(Volet.class).stream().allMatch(Volet::estFerme));
        assertTrue(maison.getAppareils(Serrure.class).stream().allMatch(Serrure::estVerrouillee));
    }
}
