package ma.projet.maisonconnectee.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.projet.maisonconnectee.simulation.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * T11.3 : la surveillance des anomalies publie un évènement (donc une notification) pour
 * chaque nouvelle anomalie, une seule fois. Le service d'IA est simulé avec Mockito.
 */
@ExtendWith(MockitoExtension.class)
class SurveillanceAnomaliesTest {

    private static final LocalDateTime H8 = LocalDateTime.of(2026, 12, 7, 8, 0);

    @Mock
    private ServiceIA ia;

    private final EventBus bus = new EventBus();
    private final List<AnomalieDetecteeEvenement> publiees = new ArrayList<>();
    private SurveillanceAnomalies surveillance;

    @BeforeEach
    void preparer() {
        bus.abonner(AnomalieDetecteeEvenement.class, publiees::add);
        surveillance = new SurveillanceAnomalies(ia, bus);
    }

    private static ServiceIA.Episode episode(LocalDateTime debut) {
        Anomalie heure = new Anomalie(debut, Duration.ofHours(1), 3.0, 0.5, 6.0, Anomalie.Gravite.FORTE, "test");
        return new ServiceIA.Episode(List.of(heure), List.of(new ServiceIA.Cause("Climatiseur", 2.5)));
    }

    @Test
    @DisplayName("Les anomalies déjà là au démarrage ne déclenchent pas de notification")
    void premiereDetectionSilencieuse() {
        when(ia.anomalies(any())).thenReturn(List.of(episode(H8.minusHours(5))));
        surveillance.surTicTac(H8);
        assertTrue(publiees.isEmpty());
    }

    @Test
    @DisplayName("Une nouvelle anomalie est publiée une seule fois")
    void nouvelleAnomalie() {
        ServiceIA.Episode ancienne = episode(H8.minusHours(5));
        ServiceIA.Episode nouvelle = episode(H8);
        when(ia.anomalies(any())).thenReturn(List.of(ancienne), List.of(ancienne, nouvelle));

        surveillance.surTicTac(H8);
        List<ServiceIA.Episode> annoncees = surveillance.surTicTac(H8.plusHours(1));
        surveillance.surTicTac(H8.plusHours(2));

        assertEquals(List.of(nouvelle), annoncees);
        assertEquals(1, publiees.size(), "pas de doublon l'heure suivante");
        assertEquals(nouvelle, publiees.get(0).episode());
    }

    @Test
    @DisplayName("L'analyse n'a lieu qu'une fois par heure simulée")
    void uneFoisParHeure() {
        when(ia.anomalies(any())).thenReturn(List.of());
        surveillance.surTicTac(H8.plusMinutes(5));
        surveillance.surTicTac(H8.plusMinutes(10));
        surveillance.surTicTac(H8.plusMinutes(55));
        verify(ia, times(1)).anomalies(any());
    }

    @Test
    @DisplayName("Pas assez d'historique : rien n'est publié et rien ne plante")
    void historiqueInsuffisant() {
        when(ia.anomalies(any())).thenThrow(new AnalyseImpossibleException("il faut plus de 24 h"));
        assertTrue(surveillance.surTicTac(H8).isEmpty());
        assertTrue(publiees.isEmpty());
    }
}
