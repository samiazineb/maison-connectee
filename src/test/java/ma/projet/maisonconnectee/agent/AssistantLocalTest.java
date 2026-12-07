package ma.projet.maisonconnectee.agent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.ui.ContexteApplication;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** T10.1 : l'assistant en mode local (hors ligne) comprend et exécute des phrases simples. */
class AssistantLocalTest {

    private ContexteApplication contexte;
    private Maison maison;
    private Assistant assistant;

    @BeforeEach
    void preparer() {
        maison = MaisonDemo.creer();
        contexte = new ContexteApplication(maison, LocalDateTime.of(2026, 12, 7, 20, 0), 60);
        ScenariosDemo.creer(maison).forEach(contexte.getScenarios()::ajouter);
        assistant = contexte.getAssistant();
        assistant.setMode(Assistant.Mode.LOCAL); // pas de réseau pendant les tests
    }

    @AfterEach
    void arreter() {
        contexte.arreter();
    }

    private Appareil appareil(String nom) {
        return maison.getAppareils().stream().filter(a -> a.getNom().equals(nom)).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("« allume la lampe de la cuisine » allume cette lampe")
    void allumer() {
        ReponseAgent reponse = assistant.repondre("allume la lampe de la cuisine");
        assertTrue(reponse.aAgi(), reponse.texte());
        assertTrue(((Lampe) appareil("Lampe de la cuisine")).estAllume());
    }

    @Test
    @DisplayName("« lance le scénario bonne nuit » ferme tous les volets")
    void scenario() {
        maison.getAppareils(Volet.class).forEach(Volet::ouvrir);
        ReponseAgent reponse = assistant.repondre("lance le scénario bonne nuit");
        assertTrue(reponse.aAgi(), reponse.texte());
        assertTrue(maison.getAppareils(Volet.class).stream().allMatch(Volet::estFerme));
    }

    @Test
    @DisplayName("Une phrase incomprise ne change rien")
    void incompris() {
        ReponseAgent reponse = assistant.repondre("quelle est la capitale du Pérou ?");
        assertFalse(reponse.aAgi());
        assertTrue(maison.getAppareils(Lampe.class).stream().noneMatch(Lampe::estAllume));
    }
}
