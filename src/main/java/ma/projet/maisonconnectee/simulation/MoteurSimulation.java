package ma.projet.maisonconnectee.simulation;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.capteur.Capteur;
import ma.projet.maisonconnectee.domain.capteur.CapteurHumidite;
import ma.projet.maisonconnectee.domain.capteur.CapteurLuminosite;
import ma.projet.maisonconnectee.domain.capteur.CapteurMouvement;
import ma.projet.maisonconnectee.domain.capteur.CapteurOuverture;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import ma.projet.maisonconnectee.domain.capteur.DetecteurFumee;

/**
 * Moteur de simulation (T2.3 + T2.5).
 *
 * À chaque battement de l'horloge ({@link TicTacEvenement}), il :
 *   - accumule la consommation d'énergie des appareils allumés (T2.5) ;
 *   - met à jour les capteurs avec des valeurs réalistes (T2.3 + T2.4).
 *
 * Il ne gère PAS le temps lui-même : il RÉAGIT à l'horloge via l'EventBus.
 * C'est l'interopérabilité en action (patron Observer) : l'horloge ne connaît
 * pas le moteur, elle publie juste des battements.
 */
public class MoteurSimulation {

    private static final Logger log = LoggerFactory.getLogger(MoteurSimulation.class);

    /** Les capteurs de lumière sont à l'intérieur : ils reçoivent une fraction du jour extérieur. */
    private static final double FACTEUR_LUMIERE_INTERIEURE = 0.1;

    private final Maison maison;
    private final ModeleAmbiance ambiance = new ModeleAmbiance();
    private final Random alea = new Random();
    private LocalDateTime dernierInstant;

    public MoteurSimulation(Maison maison, EventBus bus, LocalDateTime instantInitial) {
        this.maison = maison;
        this.dernierInstant = instantInitial;
        bus.abonner(TicTacEvenement.class, this::surTicTac);
        log.info("Moteur de simulation prêt ({} appareils)", maison.getAppareils().size());
    }

    /** Appelé automatiquement à chaque battement de l'horloge. */
    private void surTicTac(TicTacEvenement evenement) {
        LocalDateTime instant = evenement.getInstant();
        long secondesEcoulees = Duration.between(dernierInstant, instant).getSeconds();
        dernierInstant = instant;

        accumulerConsommation(secondesEcoulees); // T2.5
        mettreAJourCapteurs(instant);            // T2.3 + T2.4
    }

    /** T2.5 : énergie (kWh) = puissance actuelle (W) × durée (h) / 1000, pour chaque appareil. */
    private void accumulerConsommation(long secondesEcoulees) {
        double heures = secondesEcoulees / 3600.0;
        for (Appareil appareil : maison.getAppareils()) {
            double kwh = appareil.getPuissanceActuelle() * heures / 1000.0;
            if (kwh > 0) {
                appareil.ajouterEnergie(kwh);
            }
        }
    }

    /** T2.3 + T2.4 : donne une nouvelle mesure réaliste à chaque capteur. */
    private void mettreAJourCapteurs(LocalDateTime instant) {
        double temperature = ambiance.temperatureExterieure(instant);
        double humidite = ambiance.humidite(instant);
        double lumiere = ambiance.luminosite(instant) * FACTEUR_LUMIERE_INTERIEURE;
        double probaMouvement = ambiance.probabiliteMouvement(instant);

        // getAppareils(Capteur.class) : polymorphisme + généricité -> tous les capteurs d'un coup.
        for (Capteur<?> capteur : maison.getAppareils(Capteur.class)) {
            if (capteur instanceof CapteurTemperature t) {
                t.setMesure(borne(temperature + bruit(0.4), t.getValeurMin(), t.getValeurMax()));
            } else if (capteur instanceof CapteurHumidite h) {
                h.setMesure(borne(humidite + bruit(2), h.getValeurMin(), h.getValeurMax()));
            } else if (capteur instanceof CapteurLuminosite l) {
                l.setMesure(borne(lumiere, l.getValeurMin(), l.getValeurMax()));
            } else if (capteur instanceof CapteurMouvement m) {
                m.setMesure(alea.nextDouble() < probaMouvement);
            } else if (capteur instanceof CapteurOuverture o) {
                o.setMesure(alea.nextDouble() < 0.05); // rarement ouvert
            } else if (capteur instanceof DetecteurFumee d) {
                d.setMesure(false); // pas d'incendie, heureusement
            }
        }
    }

    /** Petit aléa entre -ampleur et +ampleur, pour que les mesures ne soient pas trop "plates". */
    private double bruit(double ampleur) {
        return (alea.nextDouble() * 2 - 1) * ampleur;
    }

    private static double borne(double valeur, double min, double max) {
        return Math.max(min, Math.min(max, valeur));
    }
}
