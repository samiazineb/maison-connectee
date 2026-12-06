package ma.projet.maisonconnectee.simulation;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Horloge de simulation (T2.1).
 *
 * Elle fait avancer un temps "virtuel" plus vite que le temps réel.
 * À chaque battement réel (1 seconde), elle avance le temps simulé de
 * {@code vitesse} secondes, puis publie un {@link TicTacEvenement} sur
 * l'{@link EventBus}.
 *
 * Exemple : vitesse = 60  ->  1 seconde réelle = 1 minute simulée.
 *
 * Remarque : cette classe est 100% Java (pas de JavaFX), donc facile à
 * tester et à démontrer dans la console.
 */
public class Horloge {

    private static final Logger log = LoggerFactory.getLogger(Horloge.class);

    private final EventBus bus;
    private volatile LocalDateTime maintenant; // temps simulé courant
    private volatile int vitesse;              // facteur d'accélération

    // Un petit "ordonnanceur" qui exécute une action à intervalle régulier.
    private final ScheduledExecutorService ordonnanceur =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "horloge-simulation");
                t.setDaemon(true); // se termine automatiquement à la fermeture de l'app
                return t;
            });
    private ScheduledFuture<?> tache;

    public Horloge(EventBus bus, LocalDateTime debut, int vitesse) {
        this.bus = bus;
        this.maintenant = debut;
        this.vitesse = vitesse;
    }

    /** Fait avancer le temps simulé d'un battement, puis prévient tout le monde. */
    private void avancer() {
        maintenant = maintenant.plusSeconds(vitesse);
        bus.publier(new TicTacEvenement(maintenant));
    }

    /** Démarre (ou reprend) l'écoulement du temps : un battement par seconde réelle. */
    public synchronized void demarrer() {
        if (tache == null || tache.isCancelled()) {
            tache = ordonnanceur.scheduleAtFixedRate(this::avancer, 1, 1, TimeUnit.SECONDS);
            log.info("Horloge démarrée (vitesse x{})", vitesse);
        }
    }

    /** Met le temps en pause (on pourra reprendre avec {@link #demarrer()}). */
    public synchronized void pause() {
        if (tache != null) {
            tache.cancel(false);
            tache = null;
            log.info("Horloge en pause");
        }
    }

    /** Arrête définitivement l'horloge et libère les ressources. */
    public void arreter() {
        ordonnanceur.shutdownNow();
    }

    public void setVitesse(int vitesse) {
        this.vitesse = vitesse;
    }

    public int getVitesse() {
        return vitesse;
    }

    /** @return le temps simulé courant. */
    public LocalDateTime maintenant() {
        return maintenant;
    }
}
