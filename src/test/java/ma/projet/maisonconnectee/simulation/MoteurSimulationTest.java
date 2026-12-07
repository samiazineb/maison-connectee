package ma.projet.maisonconnectee.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.actionneur.Chauffage;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.capteur.CapteurHumidite;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** T10.1 : la simulation (consommation d'énergie et capteurs) pilotée par des battements. */
class MoteurSimulationTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 7, 8, 0);

    private final EventBus bus = new EventBus();
    private Lampe lampe;
    private Chauffage radiateur;
    private CapteurTemperature thermometre;
    private CapteurHumidite hygrometre;

    @BeforeEach
    void preparer() {
        Maison maison = new Maison("Test");
        Piece salon = maison.ajouterPiece(new Piece("Salon"));
        lampe = salon.ajouter(new Lampe("Lampe"));
        radiateur = salon.ajouter(new Chauffage("Radiateur"));
        thermometre = salon.ajouter(new CapteurTemperature("Température"));
        hygrometre = salon.ajouter(new CapteurHumidite("Humidité"));
        new MoteurSimulation(maison, bus, DEBUT);
    }

    @Test
    @DisplayName("Énergie = puissance × durée : une lampe allumée une heure")
    void energieUneHeure() {
        lampe.allumer();
        bus.publier(new TicTacEvenement(DEBUT.plusHours(1)));
        assertEquals(lampe.getPuissanceNominale() / 1000.0, lampe.getEnergieConsommee(), 1e-9);
        assertEquals(0, radiateur.getEnergieConsommee(), "un appareil éteint ne consomme rien");
    }

    @Test
    @DisplayName("L'énergie s'accumule sur plusieurs battements")
    void energieCumulee() {
        radiateur.allumer();
        for (int minute = 1; minute <= 30; minute++) {
            bus.publier(new TicTacEvenement(DEBUT.plusMinutes(minute)));
        }
        // 2000 W pendant 30 min = 1 kWh
        assertEquals(radiateur.getPuissanceNominale() * 0.5 / 1000.0, radiateur.getEnergieConsommee(), 1e-9);
    }

    @Test
    @DisplayName("Les capteurs reçoivent des mesures dans leurs bornes")
    void capteursMisAJour() {
        for (int heure = 1; heure <= 48; heure++) {
            bus.publier(new TicTacEvenement(DEBUT.plusHours(heure)));
            double t = thermometre.getMesure();
            double h = hygrometre.getMesure();
            assertTrue(t >= thermometre.getValeurMin() && t <= thermometre.getValeurMax());
            assertTrue(h >= hygrometre.getValeurMin() && h <= hygrometre.getValeurMax());
        }
    }
}
