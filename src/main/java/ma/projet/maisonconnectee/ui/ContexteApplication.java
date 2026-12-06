package ma.projet.maisonconnectee.ui;

import java.time.LocalDateTime;
import java.util.Objects;

import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.regle.MoteurRegles;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.PlanificateurScenarios;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.Horloge;
import ma.projet.maisonconnectee.simulation.MoteurSimulation;

/**
 * Regroupe les objets partagés par tous les écrans de l'application (T3.1) :
 * la maison, le bus d'événements, l'horloge, le moteur de simulation, les scénarios (phase 5) et
 * les règles (phase 6).
 *
 * <p>Plutôt que des variables globales ({@code static}), on crée <b>un seul</b> contexte au
 * démarrage et on le <b>transmet</b> à chaque contrôleur d'écran (injection de dépendances,
 * voir {@link ChargeurVue}). Chaque écran reçoit ainsi exactement ce dont il a besoin, et on
 * pourrait lui donner un faux contexte pour le tester.
 */
public class ContexteApplication {

    private final Maison maison;
    private final EventBus bus;
    private final Horloge horloge;
    private final GestionnaireScenarios scenarios;
    private final MoteurRegles regles;
    private final GestionnaireTheme theme = new GestionnaireTheme();

    /**
     * Crée le contexte et branche la simulation (phase 2) sur la maison.
     * L'horloge est créée <b>à l'arrêt</b> : c'est l'utilisateur qui la démarre (T3.4).
     *
     * @param maison  la maison à piloter
     * @param debut   instant simulé de départ
     * @param vitesse facteur d'accélération de l'horloge (secondes simulées par seconde réelle)
     */
    public ContexteApplication(Maison maison, LocalDateTime debut, int vitesse) {
        this.maison = Objects.requireNonNull(maison, "La maison est obligatoire");
        this.bus = new EventBus();
        // Le moteur s'abonne lui-même au bus : pas besoin de garder sa référence.
        new MoteurSimulation(maison, bus, debut);
        // Les scénarios (T5.2) et leur planificateur, qui écoute lui aussi l'horloge (T5.4).
        this.scenarios = new GestionnaireScenarios(bus);
        new PlanificateurScenarios(scenarios, bus, debut);
        // Les règles (T6.3) : abonnées après le moteur de simulation, elles voient des capteurs à jour.
        this.regles = new MoteurRegles(bus);
        this.horloge = new Horloge(bus, debut, vitesse);
    }

    /**
     * Retourne la maison pilotée par l'application.
     *
     * @return la maison
     */
    public Maison getMaison() {
        return maison;
    }

    /**
     * Retourne le bus d'événements partagé.
     *
     * @return le bus
     */
    public EventBus getBus() {
        return bus;
    }

    /**
     * Retourne l'horloge de simulation.
     *
     * @return l'horloge
     */
    public Horloge getHorloge() {
        return horloge;
    }

    /**
     * Retourne les scénarios de la maison (phase 5).
     *
     * @return le gestionnaire de scénarios
     */
    public GestionnaireScenarios getScenarios() {
        return scenarios;
    }

    /**
     * Retourne le moteur des règles d'automatisation (phase 6).
     *
     * @return le moteur de règles
     */
    public MoteurRegles getRegles() {
        return regles;
    }

    /**
     * Retourne le gestionnaire du thème clair / sombre (T3.5).
     *
     * @return le gestionnaire de thème
     */
    public GestionnaireTheme getTheme() {
        return theme;
    }

    /** Arrête proprement la simulation ; à appeler à la fermeture de l'application. */
    public void arreter() {
        horloge.pause();
        horloge.arreter();
    }
}
