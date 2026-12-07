package ma.projet.maisonconnectee.regle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.regle.condition.Condition;
import ma.projet.maisonconnectee.simulation.AbonneEvenement;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** T10.1 : le moteur de règles (front montant, anti-rebond, priorités, erreurs). */
class MoteurReglesTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 7, 8, 0);

    private EventBus bus;
    private MoteurRegles moteur;
    private Condition condition;
    private Action action;

    @BeforeEach
    void preparer() {
        bus = new EventBus();
        moteur = new MoteurRegles(bus);
        condition = mock(Condition.class);
        action = mock(Action.class);
        when(action.getAppareilsVises()).thenReturn(Set.of());
    }

    private Regle regle(String nom, Duration antiRebond) {
        return moteur.ajouter(new Regle(nom, condition, action, Priorite.NORMALE, antiRebond));
    }

    @Test
    @DisplayName("La règle agit quand sa condition devient vraie, une seule fois tant qu'elle le reste")
    void frontMontant() {
        Regle regle = regle("R", Duration.ZERO);
        when(condition.estVerifiee(any())).thenReturn(true);
        assertEquals(List.of(regle), moteur.evaluer(T0));
        assertTrue(moteur.evaluer(T0.plusMinutes(1)).isEmpty(), "toujours vraie : pas de nouveau déclenchement");
        verify(action, times(1)).executer();

        when(condition.estVerifiee(any())).thenReturn(false);
        moteur.evaluer(T0.plusMinutes(2));
        when(condition.estVerifiee(any())).thenReturn(true);
        moteur.evaluer(T0.plusMinutes(3));
        verify(action, times(2)).executer();
        assertEquals(2, regle.getNombreDeclenchements());
    }

    @Test
    @DisplayName("L'anti-rebond empêche une règle d'agir trop souvent")
    void antiRebond() {
        regle("R", Duration.ofMinutes(5));
        when(condition.estVerifiee(any())).thenReturn(true, false, true, false, true);
        moteur.evaluer(T0);                   // agit
        moteur.evaluer(T0.plusMinutes(1));    // fausse : réarmée
        moteur.evaluer(T0.plusMinutes(2));    // vraie mais dans les 5 min : bloquée
        moteur.evaluer(T0.plusMinutes(3));
        moteur.evaluer(T0.plusMinutes(6));    // vraie, délai écoulé : agit
        verify(action, times(2)).executer();
    }

    @Test
    @DisplayName("Une règle désactivée n'agit pas")
    void desactivee() {
        Regle regle = regle("R", Duration.ZERO);
        regle.setActive(false);
        when(condition.estVerifiee(any())).thenReturn(true);
        moteur.evaluer(T0);
        verify(action, never()).executer();
    }

    @Test
    @DisplayName("Deux règles ne peuvent pas porter le même nom")
    void nomUnique() {
        regle("Nuit", Duration.ZERO);
        assertThrows(IllegalArgumentException.class, () -> regle("Nuit", Duration.ZERO));
        assertTrue(moteur.trouver("Nuit").isPresent());
    }

    @Test
    @DisplayName("Une action qui échoue est annoncée sans arrêter le moteur")
    @SuppressWarnings("unchecked")
    void erreurAnnoncee() {
        AbonneEvenement<RegleDeclencheeEvenement> abonne = mock(AbonneEvenement.class);
        bus.abonner(RegleDeclencheeEvenement.class, abonne);
        doThrow(new IllegalStateException("appareil retiré")).when(action).executer();
        when(condition.estVerifiee(any())).thenReturn(true);
        regle("En panne", Duration.ZERO);

        Action autre = mock(Action.class);
        when(autre.getAppareilsVises()).thenReturn(Set.of());
        Condition toujours = mock(Condition.class);
        when(toujours.estVerifiee(any())).thenReturn(true);
        moteur.ajouter(new Regle("Saine", toujours, autre, Priorite.NORMALE, Duration.ZERO));

        moteur.evaluer(T0);
        verify(autre).executer();
        ArgumentCaptor<RegleDeclencheeEvenement> annonces = ArgumentCaptor.forClass(RegleDeclencheeEvenement.class);
        verify(abonne, times(2)).surEvenement(annonces.capture());
        assertEquals(1, annonces.getAllValues().stream().filter(e -> !e.reussie()).count());
        assertEquals("appareil retiré", annonces.getAllValues().stream()
                .filter(e -> !e.reussie()).findFirst().orElseThrow().erreur());
    }

    @Test
    @DisplayName("Priorités : une règle moins prioritaire attend que l'appareil soit libéré")
    void priorites() {
        Lampe lampe = new Lampe("Lampe");
        Condition toujours = mock(Condition.class);
        when(toujours.estVerifiee(any())).thenReturn(true);
        Regle haute = moteur.ajouter(new Regle("Haute", toujours,
                new ActionAppareil(lampe, Operation.ALLUMER), Priorite.HAUTE, Duration.ofMinutes(10)));
        Regle basse = moteur.ajouter(new Regle("Basse", toujours,
                new ActionAppareil(lampe, Operation.ETEINDRE), Priorite.BASSE, Duration.ZERO));

        assertEquals(List.of(haute), moteur.evaluer(T0), "la plus prioritaire passe d'abord");
        assertTrue(lampe.estAllume());
        assertSame(haute, moteur.getReservation(lampe, T0.plusMinutes(1)).orElseThrow());
        assertTrue(basse.getBlocage().isPresent(), "la règle basse est en attente");

        assertEquals(List.of(basse), moteur.evaluer(T0.plusMinutes(10)), "réservation écoulée : la basse agit");
        assertFalse(lampe.estAllume());
    }

    @Test
    @DisplayName("Le moteur réagit aux battements de l'horloge publiés sur le bus")
    void abonneAuBus() {
        regle("R", Duration.ZERO);
        when(condition.estVerifiee(any())).thenReturn(true);
        bus.publier(new TicTacEvenement(T0));
        verify(action, atLeastOnce()).executer();
    }

    @Test
    @DisplayName("Les règles de démonstration se créent sur la maison de démonstration")
    void reglesDemo() {
        Maison maison = MaisonDemo.creer();
        List<Regle> regles = ReglesDemo.creer(maison);
        assertFalse(regles.isEmpty());
        regles.forEach(moteur::ajouter);
        for (int minute = 0; minute < 24 * 60; minute += 15) {
            moteur.evaluer(T0.plusMinutes(minute));
        }
        assertEquals(regles.size(), moteur.getRegles().size());
    }
}
