package ma.projet.maisonconnectee.simulation;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.capteur.CapteurLuminosite;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;

/**
 * Démonstration qui VALIDE toute la Phase 2 (T2.1 → T2.5).
 *
 * Lance cette classe (bouton ▶ Run au-dessus de "main"). Dans la console, tu verras,
 * heure par heure sur une journée simulée :
 *   - l'HEURE qui avance tout seule        (T2.1 Horloge)
 *   - reçue via le bus de messages          (T2.2 EventBus)
 *   - la TEMPÉRATURE et la LUMIÈRE qui suivent le cycle jour/nuit  (T2.3 + T2.4)
 *   - la CONSOMMATION totale qui augmente   (T2.5)
 */
public class DemoSimulation {

    private static final Logger log = LoggerFactory.getLogger(DemoSimulation.class);

    public static void main(String[] args) throws InterruptedException {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("EEEE HH'h'", Locale.FRENCH);

        // La maison de démonstration (Phase 1, faite par l'autre binôme)
        Maison maison = MaisonDemo.creer();

        EventBus bus = new EventBus();
        LocalDateTime debut = LocalDateTime.of(2026, 1, 1, 0, 0);

        // vitesse x3600 : 1 seconde réelle = 1 heure simulée -> une journée en ~24 secondes
        int vitesse = 3600;

        // Le moteur s'abonne AVANT l'affichage : il met à jour les capteurs/conso en premier.
        // (pas besoin de garder la référence : il s'enregistre tout seul sur le bus)
        new MoteurSimulation(maison, bus, debut);
        Horloge horloge = new Horloge(bus, debut, vitesse);

        // On observe un capteur de température et un de luminosité
        CapteurTemperature temp = maison.getAppareils(CapteurTemperature.class).get(0);
        CapteurLuminosite lumiere = maison.getAppareils(CapteurLuminosite.class).get(0);

        bus.abonner(TicTacEvenement.class, e -> log.info(
                "{} | 🌡️ {} °C | 🔆 {} lux | ⚡ conso maison = {} kWh",
                e.getInstant().format(format),
                String.format(Locale.ROOT, "%.1f", temp.getMesure()),
                String.format(Locale.ROOT, "%.0f", lumiere.getMesure()),
                String.format(Locale.ROOT, "%.4f", maison.getEnergieConsommee())));

        log.info("=== Démo : une journée simulée (vitesse x{}) — patiente ~26 secondes ===", vitesse);
        horloge.demarrer();

        Thread.sleep(26_000); // ~26 heures simulées

        horloge.pause();
        horloge.arreter();
        log.info("=== Fin ✅  Conso totale de la maison : {} kWh ===",
                String.format(Locale.ROOT, "%.4f", maison.getEnergieConsommee()));
    }
}
