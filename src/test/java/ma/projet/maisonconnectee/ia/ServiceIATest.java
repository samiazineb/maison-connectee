package ma.projet.maisonconnectee.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.ia.habitude.SuggestionRegle;
import ma.projet.maisonconnectee.ia.prediction.PredicteurAutomatique;
import ma.projet.maisonconnectee.regle.ReglesDemo;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import ma.projet.maisonconnectee.ui.ContexteApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * T10.1 : la façade de l'IA sur cinq jours simulés de la maison de démonstration, avec une
 * habitude (lampe du bureau vers 19 h) et un accident (trois radiateurs allumés de 14 h à 15 h).
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ServiceIATest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 1, 7, 0);
    private static final LocalDateTime PIC = LocalDateTime.of(2026, 12, 5, 14, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 12, 5, 16, 0);
    private static final List<String> RADIATEURS =
            List.of("Radiateur chambre parentale", "Radiateur chambre enfant", "Sèche-serviettes");

    private ContexteApplication contexte;
    private ServiceIA ia;

    @BeforeAll
    void simulerCinqJours() {
        Maison maison = MaisonDemo.creer();
        contexte = new ContexteApplication(maison, DEBUT, 60);
        ScenariosDemo.creer(maison).forEach(contexte.getScenarios()::ajouter);
        ReglesDemo.creer(maison).forEach(contexte.getRegles()::ajouter);
        ia = contexte.getIA();

        Map<LocalDateTime, Runnable> gestes = Map.of(
                LocalDateTime.of(2026, 12, 1, 19, 5), () -> allumer("Lampe de bureau", true),
                LocalDateTime.of(2026, 12, 2, 18, 55), () -> allumer("Lampe de bureau", true),
                LocalDateTime.of(2026, 12, 3, 19, 0), () -> allumer("Lampe de bureau", true),
                PIC, () -> RADIATEURS.forEach(r -> allumer(r, true)),
                PIC.plusHours(1), () -> RADIATEURS.forEach(r -> allumer(r, false)));
        for (LocalDateTime t = DEBUT.plusMinutes(1); !t.isAfter(FIN); t = t.plusMinutes(1)) {
            Runnable geste = gestes.get(t);
            if (geste != null) {
                geste.run();
            }
            contexte.getBus().publier(new TicTacEvenement(t));
        }
    }

    @AfterAll
    void arreter() {
        contexte.arreter();
    }

    private void allumer(String nom, boolean allume) {
        Allumable appareil = (Allumable) contexte.getMaison().getAppareils().stream()
                .filter(a -> a.getNom().equals(nom)).findFirst().orElseThrow();
        if (allume) {
            appareil.allumer();
        } else {
            appareil.eteindre();
        }
    }

    @Test
    @DisplayName("Le pic des radiateurs est le seul épisode anormal, et ses causes sont trouvées")
    void anomalie() {
        List<ServiceIA.Episode> episodes = ia.anomalies(FIN);
        assertEquals(1, episodes.size(), "un seul épisode : " + episodes);
        ServiceIA.Episode episode = episodes.get(0);
        assertEquals(PIC, episode.debut());
        assertTrue(episode.causes().stream().allMatch(c -> RADIATEURS.contains(c.appareil())));
        assertEquals(3, episode.causes().size());
    }

    @Test
    @DisplayName("La prévision du lendemain ignore l'accident (heure corrigée avant l'apprentissage)")
    void prevision() {
        ServiceIA.Prevision prevision = ia.prevoir(FIN, contexte.getTarif());
        assertTrue(prevision.heuresCorrigees() >= 1);
        assertTrue(prevision.energie() > 0 && prevision.cout() > 0);
        double maxPrevu = prevision.prevision().points().stream()
                .mapToDouble(SerieTemporelle.Point::valeur).max().orElseThrow();
        assertTrue(maxPrevu < 5, "pas de pic recopié : " + maxPrevu + " kWh");
    }

    @Test
    @DisplayName("Les modèles de base sont comparés sur la dernière journée (l'automatique choisit parmi eux)")
    void comparaison() {
        List<ServiceIA.ComparaisonModele> comparaisons = ia.comparerModeles(FIN);
        long modelesDeBase = ia.getPredicteurs().stream().filter(p -> !(p instanceof PredicteurAutomatique)).count();
        assertEquals(modelesDeBase, comparaisons.size());
        assertTrue(comparaisons.stream().anyMatch(c -> c.metriques() != null));
    }

    @Test
    @DisplayName("La vérification de la détection signale un pic artificiel")
    void verification() {
        assertTrue(ia.verifierDetection(FIN).signale());
    }

    @Test
    @DisplayName("Des conseils d'économie sont proposés")
    void conseils() {
        List<Recommandation> conseils = ia.recommandations(FIN, contexte.getTarif());
        assertFalse(conseils.isEmpty());
        assertTrue(conseils.stream().allMatch(c -> !c.titre().isBlank()));
    }

    @Test
    @DisplayName("L'habitude « lampe du bureau vers 19 h » devient une règle suggérée")
    void suggestions() {
        List<SuggestionRegle> suggestions = ia.suggestions(FIN);
        assertTrue(suggestions.stream().anyMatch(s -> s.nom().contains("Lampe de bureau")),
                suggestions.stream().map(SuggestionRegle::nom).toList().toString());
    }

    @Test
    @DisplayName("La série horaire couvre la profondeur demandée")
    void serieHoraire() {
        SerieTemporelle serie = ia.serieHoraire(FIN, Duration.ofDays(2));
        assertEquals(48, serie.taille());
    }
}
