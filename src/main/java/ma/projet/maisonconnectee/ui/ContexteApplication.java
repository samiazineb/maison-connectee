package ma.projet.maisonconnectee.ui;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

import ma.projet.maisonconnectee.agent.Assistant;
import ma.projet.maisonconnectee.agent.EnvironnementAgent;
import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.consommation.TarifHeuresCreuses;
import ma.projet.maisonconnectee.consommation.TarifUnique;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.ia.ServiceIA;
import ma.projet.maisonconnectee.ia.habitude.JournalActivite;
import ma.projet.maisonconnectee.regle.MoteurRegles;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.PlanificateurScenarios;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.Horloge;
import ma.projet.maisonconnectee.simulation.MoteurSimulation;

/**
 * Regroupe les objets partagés par tous les écrans de l'application (T3.1) :
 * la maison, le bus d'événements, l'horloge, le moteur de simulation, les scénarios (phase 5) et
 * les règles (phase 6), l'historique de consommation et le tarif (phase 7), l'IA analytique (phase 8) et
 * l'assistant conversationnel (phase 9).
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
    private final HistoriqueConsommation historique;
    private final List<Tarif> tarifs;
    private volatile Tarif tarif;
    private final ServiceIA ia;
    private final Assistant assistant;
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
        // L'historique (T7.1) s'abonne juste après le moteur : il lit des compteurs à jour.
        this.historique = new HistoriqueConsommation(maison, bus, debut);
        // Les deux tarifs proposés (T7.4, T7.5), réglés dans application.properties.
        this.tarifs = List.of(
                new TarifUnique(Configuration.prixKwh()),
                new TarifHeuresCreuses(Configuration.prixKwh(), Configuration.prixKwhCreuses(),
                        LocalTime.of(Configuration.debutHeuresCreuses(), 0),
                        LocalTime.of(Configuration.finHeuresCreuses(), 0)));
        this.tarif = tarifs.get(0);
        // Les scénarios (T5.2) et leur planificateur, qui écoute lui aussi l'horloge (T5.4).
        this.scenarios = new GestionnaireScenarios(bus);
        new PlanificateurScenarios(scenarios, bus, debut);
        // Les règles (T6.3) : abonnées après le moteur de simulation, elles voient des capteurs à jour.
        this.regles = new MoteurRegles(bus);
        // Le journal des habitudes (T8.5) s'abonne après les règles : il sait ainsi quels changements
        // elles viennent de faire, et ne retient comme habitudes que les gestes de l'utilisateur.
        JournalActivite journal = new JournalActivite(maison, bus, debut);
        // L'IA analytique (phase 8) : prévision, anomalies, conseils et règles suggérées.
        this.ia = new ServiceIA(maison, historique, journal, regles, tarifs);
        this.horloge = new Horloge(bus, debut, vitesse);
        // L'assistant (phase 9) : il pilote la maison avec les mêmes objets que les écrans.
        EnvironnementAgent environnement = new EnvironnementAgent(maison, scenarios, historique,
                this::getTarif, horloge::maintenant, ia);
        this.assistant = new Assistant(environnement, Configuration.modeleClaude(), Configuration.effortClaude(),
                Assistant.Mode.depuis(Configuration.modeAssistant()));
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
     * Retourne l'historique de consommation (T7.1).
     *
     * @return l'historique
     */
    public HistoriqueConsommation getHistorique() {
        return historique;
    }

    /**
     * Retourne les tarifs proposés : tarif unique, puis heures pleines / creuses (T7.5).
     *
     * @return une liste non modifiable
     */
    public List<Tarif> getTarifs() {
        return tarifs;
    }

    /**
     * Retourne le tarif choisi, utilisé par le tableau de bord et l'écran « Consommation ».
     *
     * @return le tarif actuel
     */
    public Tarif getTarif() {
        return tarif;
    }

    /**
     * Change le tarif utilisé pour calculer les coûts.
     *
     * @param tarif le nouveau tarif
     */
    public void setTarif(Tarif tarif) {
        this.tarif = Objects.requireNonNull(tarif);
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
     * Retourne l'IA analytique : prévision, anomalies, conseils et règles suggérées (phase 8).
     *
     * @return le service d'IA
     */
    public ServiceIA getIA() {
        return ia;
    }

    /**
     * Retourne l'assistant conversationnel, qui pilote la maison en langage naturel (phase 9).
     *
     * @return l'assistant
     */
    public Assistant getAssistant() {
        return assistant;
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
