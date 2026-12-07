package ma.projet.maisonconnectee.consommation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.actionneur.Chauffage;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.MoteurSimulation;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** T10.1 : historique de consommation, tarifs et coût. */
class ConsommationTest {

    private static final LocalDateTime MINUIT = LocalDateTime.of(2026, 12, 7, 0, 0);
    private static final TarifHeuresCreuses HEURES_CREUSES =
            new TarifHeuresCreuses(1.5, 1.0, LocalTime.of(22, 0), LocalTime.of(6, 0));

    @Test
    @DisplayName("Heures creuses : plage qui passe minuit")
    void heuresCreuses() {
        assertTrue(HEURES_CREUSES.estHeureCreuse(MINUIT.withHour(23)));
        assertTrue(HEURES_CREUSES.estHeureCreuse(MINUIT.withHour(3)));
        assertFalse(HEURES_CREUSES.estHeureCreuse(MINUIT.withHour(6)));
        assertEquals(1.5, HEURES_CREUSES.prixKwh(MINUIT.withHour(12)));
        assertEquals(1.0, HEURES_CREUSES.prixKwh(MINUIT.withHour(2)));
    }

    @Test
    @DisplayName("Un tarif refuse un prix nul ou une plage vide")
    void tarifsInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new TarifUnique(0));
        assertThrows(IllegalArgumentException.class,
                () -> new TarifHeuresCreuses(1, 1, LocalTime.NOON, LocalTime.NOON));
    }

    @Test
    @DisplayName("Créneaux de 5 minutes")
    void creneaux() {
        assertEquals(MINUIT.withHour(7).withMinute(40),
                HistoriqueConsommation.debutCreneau(MINUIT.withHour(7).withMinute(43).withSecond(20)));
    }

    @Test
    @DisplayName("L'historique répartit l'énergie par appareil, par pièce et par tarif")
    void historiqueEtBilan() {
        Maison maison = new Maison("Test");
        Piece salon = maison.ajouterPiece(new Piece("Salon"));
        Piece chambre = maison.ajouterPiece(new Piece("Chambre"));
        Lampe lampe = salon.ajouter(new Lampe("Lampe"));
        Chauffage radiateur = chambre.ajouter(new Chauffage("Radiateur"));
        EventBus bus = new EventBus();
        new MoteurSimulation(maison, bus, MINUIT);
        HistoriqueConsommation historique = new HistoriqueConsommation(maison, bus, MINUIT);

        // Radiateur (2000 W) allumé de 0 h à 2 h (heures creuses), lampe (10 W) de 0 h à 10 h.
        lampe.allumer();
        radiateur.allumer();
        for (int minute = 1; minute <= 10 * 60; minute++) {
            if (minute == 2 * 60 + 1) {
                radiateur.eteindre();
            }
            bus.publier(new TicTacEvenement(MINUIT.plusMinutes(minute)));
        }

        LocalDateTime fin = MINUIT.plusHours(10);
        double eRadiateur = radiateur.getPuissanceNominale() * 2 / 1000;
        double eLampe = lampe.getPuissanceNominale() * 10 / 1000;
        assertEquals(eRadiateur + eLampe, historique.energie(MINUIT, fin), 1e-6);
        Map<String, Double> parPiece = historique.parPiece(MINUIT, fin);
        assertEquals(eRadiateur, parPiece.get("Chambre"), 1e-6);
        assertEquals(eLampe, parPiece.get("Salon"), 1e-6);

        BilanCout bilan = historique.bilan(MINUIT, fin, HEURES_CREUSES);
        double eLampeCreuses = lampe.getPuissanceNominale() * 6 / 1000;
        assertEquals(eRadiateur + eLampeCreuses, bilan.energieCreuses(), 1e-6);
        assertEquals(eLampe - eLampeCreuses, bilan.energiePleines(), 1e-6);
        assertEquals(bilan.energieCreuses() * 1.0 + bilan.energiePleines() * 1.5, bilan.cout(), 1e-6);
        assertEquals(bilan.cout(), historique.bilan(MINUIT, fin, new TarifUnique(1.5)).cout()
                - bilan.energieCreuses() * 0.5, 1e-6);
    }
}
