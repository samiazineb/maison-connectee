package ma.projet.maisonconnectee.simulation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import ma.projet.maisonconnectee.regle.RegleDeclencheeEvenement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** T10.1 : le bus d'évènements (patron Observateur), testé avec des abonnés simulés par Mockito. */
@ExtendWith(MockitoExtension.class)
class EventBusTest {

    @Mock
    private AbonneEvenement<TicTacEvenement> abonne;

    @Mock
    private AbonneEvenement<TicTacEvenement> autreAbonne;

    @Mock
    private AbonneEvenement<RegleDeclencheeEvenement> abonneRegles;

    private final EventBus bus = new EventBus();

    @Test
    @DisplayName("Un abonné reçoit les évènements de son type")
    void abonneRecoit() {
        bus.abonner(TicTacEvenement.class, abonne);
        TicTacEvenement evenement = new TicTacEvenement(LocalDateTime.of(2026, 12, 7, 8, 0));
        bus.publier(evenement);
        verify(abonne).surEvenement(evenement);
    }

    @Test
    @DisplayName("Un abonné ne reçoit pas les évènements d'un autre type")
    void filtrageParType() {
        bus.abonner(RegleDeclencheeEvenement.class, abonneRegles);
        bus.publier(new TicTacEvenement(LocalDateTime.of(2026, 12, 7, 8, 0)));
        verify(abonneRegles, never()).surEvenement(any());
    }

    @Test
    @DisplayName("Tous les abonnés d'un type sont prévenus")
    void plusieursAbonnes() {
        bus.abonner(TicTacEvenement.class, abonne);
        bus.abonner(TicTacEvenement.class, autreAbonne);
        TicTacEvenement evenement = new TicTacEvenement(LocalDateTime.of(2026, 12, 7, 8, 0));
        bus.publier(evenement);
        verify(abonne).surEvenement(evenement);
        verify(autreAbonne).surEvenement(evenement);
    }
}
