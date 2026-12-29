package ma.projet.maisonconnectee.ui;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import ma.projet.maisonconnectee.agent.Assistant;
import ma.projet.maisonconnectee.agent.EnvironnementAgent;
import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.consommation.TarifHeuresCreuses;
import ma.projet.maisonconnectee.consommation.TarifUnique;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.i18n.Langue;
import ma.projet.maisonconnectee.ia.ServiceIA;
import ma.projet.maisonconnectee.ia.SurveillanceAnomalies;
import ma.projet.maisonconnectee.ia.habitude.JournalActivite;
import ma.projet.maisonconnectee.persistance.ConvertisseurEtat;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde;
import ma.projet.maisonconnectee.regle.MoteurRegles;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.PlanificateurScenarios;
import ma.projet.maisonconnectee.securite.AccesRefuseException;
import ma.projet.maisonconnectee.securite.Permission;
import ma.projet.maisonconnectee.securite.ServiceUtilisateurs;
import ma.projet.maisonconnectee.securite.Utilisateur;
import ma.projet.maisonconnectee.service.ServiceAdministration;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.GroupeAbonnements;
import ma.projet.maisonconnectee.simulation.Horloge;
import ma.projet.maisonconnectee.simulation.MoteurSimulation;

/**
 * Regroupe les objets partagés par tous les écrans de l'application (T3.1) :
 * la maison, le bus d'événements, l'horloge, le moteur de simulation, les scénarios (phase 5) et
 * les règles (phase 6), l'historique de consommation et le tarif (phase 7), l'IA analytique (phase 8) et
 * l'assistant conversationnel (phase 9), la langue, la surveillance des anomalies et la
 * sauvegarde (phase 11).
 *
 * <p>Plutôt que des variables globales ({@code static}), on crée <b>un seul</b> contexte au
 * démarrage et on le <b>transmet</b> à chaque contrôleur d'écran (injection de dépendances,
 * voir {@link ChargeurVue}). Chaque écran reçoit ainsi exactement ce dont il a besoin, et on
 * pourrait lui donner un faux contexte pour le tester.
 */
public class ContexteApplication {

    private final Maison maison;
    private final EventBus bus;
    // Les écrans s'abonnent au bus par ce groupe : on coupe tout quand ils sont reconstruits.
    private final GroupeAbonnements busEcrans;
    private final Horloge horloge;
    private final GestionnaireScenarios scenarios;
    private final MoteurRegles regles;
    private final HistoriqueConsommation historique;
    private final List<Tarif> tarifs;
    private volatile Tarif tarif;
    private final ServiceIA ia;
    private final Assistant assistant;
    private final GestionnaireTheme theme = new GestionnaireTheme();
    private final GestionnaireLangue langue = new GestionnaireLangue();
    private volatile ServiceSauvegarde sauvegarde;
    // Mise en conformité : le compte connecté, la gestion des comptes et l'administration.
    private volatile Utilisateur utilisateur;
    private volatile ServiceUtilisateurs comptes;
    private final ServiceAdministration administration;
    private Consumer<String> surStructureModifiee = message -> { };
    private Runnable surDeconnexion = () -> { };
    private volatile int ongletAdministration;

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
        this.busEcrans = new GroupeAbonnements(bus);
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
        // Chaque heure simulée, les nouvelles anomalies sont annoncées sur le bus (T11.3).
        new SurveillanceAnomalies(ia, bus);
        this.horloge = new Horloge(bus, debut, vitesse);
        // L'assistant (phase 9) : il pilote la maison avec les mêmes objets que les écrans.
        EnvironnementAgent environnement = new EnvironnementAgent(maison, scenarios, historique,
                this::getTarif, horloge::maintenant, ia);
        this.assistant = new Assistant(environnement, Configuration.modeleClaude(), Configuration.effortClaude(),
                Assistant.Mode.depuis(Configuration.modeAssistant()));
        // Le service d'administration demande le compte connecté à chaque opération.
        this.administration = new ServiceAdministration(maison, scenarios, regles, historique, this::getUtilisateur);
    }

    // ----- Session : le compte connecté et ses droits -----

    /**
     * Retourne le compte connecté.
     *
     * @return le compte, ou {@code null} si personne n'est connecté
     */
    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    /**
     * Ouvre la session d'un compte (après la connexion).
     *
     * @param utilisateur le compte connecté
     */
    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    /**
     * Indique si le compte connecté a une permission (sans compte : aucune).
     *
     * @param permission la permission demandée
     * @return {@code true} si elle est accordée
     */
    public boolean peut(Permission permission) {
        Utilisateur u = utilisateur;
        return u != null && u.peut(permission);
    }

    /**
     * Vérifie que le compte connecté a une permission.
     *
     * @param permission la permission demandée
     * @throws AccesRefuseException si elle n'est pas accordée
     */
    public void verifier(Permission permission) {
        if (!peut(permission)) {
            throw new AccesRefuseException(utilisateur, permission);
        }
    }

    /**
     * Retourne le service de gestion des comptes.
     *
     * @return le service, ou {@link Optional#empty()} sans base de données (tests d'écran)
     */
    public Optional<ServiceUtilisateurs> getComptes() {
        return Optional.ofNullable(comptes);
    }

    /**
     * Branche le service de gestion des comptes.
     *
     * @param comptes le service
     */
    public void setComptes(ServiceUtilisateurs comptes) {
        this.comptes = comptes;
    }

    /**
     * Retourne le service d'administration (CRUD des pièces et des appareils).
     *
     * @return le service
     */
    public ServiceAdministration getAdministration() {
        return administration;
    }

    /**
     * Signale que des pièces ou des appareils ont été ajoutés, modifiés ou supprimés : la
     * fenêtre sauvegarde la maison, reconstruit ses écrans et affiche le message.
     *
     * @param message le message de succès à afficher
     */
    public void structureModifiee(String message) {
        surStructureModifiee.accept(message);
    }

    /**
     * Choisit ce qui est fait quand la structure de la maison change.
     *
     * @param action reçoit le message de succès ; par exemple « reconstruire les écrans »
     */
    public void setSurStructureModifiee(Consumer<String> action) {
        this.surStructureModifiee = Objects.requireNonNull(action);
    }

    /**
     * Retourne l'onglet de l'écran « Administration » à rouvrir quand les écrans sont reconstruits.
     *
     * @return le numéro de l'onglet (0 = pièces)
     */
    public int getOngletAdministration() {
        return ongletAdministration;
    }

    /**
     * Retient l'onglet affiché de l'écran « Administration ».
     *
     * @param onglet le numéro de l'onglet
     */
    public void setOngletAdministration(int onglet) {
        this.ongletAdministration = onglet;
    }

    /** Ferme la session et revient à l'écran de connexion. */
    public void deconnecter() {
        surDeconnexion.run();
    }

    /**
     * Choisit ce qui est fait à la déconnexion.
     *
     * @param action par exemple « fermer la fenêtre et afficher la connexion »
     */
    public void setSurDeconnexion(Runnable action) {
        this.surDeconnexion = Objects.requireNonNull(action);
    }

    // ----- Sauvegarde (T11.1) -----

    /**
     * Recrée un contexte à partir d'une sauvegarde relue : la maison et l'état de ses appareils,
     * les scénarios, les règles, l'historique, l'heure simulée et les préférences.
     *
     * @param restauration    ce que le {@link ConvertisseurEtat} a reconstruit
     * @param vitesseParDefaut vitesse à utiliser si la sauvegarde n'en contient pas
     * @return le contexte, prêt à être affiché
     */
    public static ContexteApplication restaurer(ConvertisseurEtat.Restauration restauration, int vitesseParDefaut) {
        EtatSauvegarde.Preferences prefs = restauration.preferences();
        int vitesse = prefs.vitesse() > 0 ? prefs.vitesse() : vitesseParDefaut;
        ContexteApplication contexte = new ContexteApplication(restauration.maison(), restauration.instant(), vitesse);
        contexte.historique.importer(restauration.origineHistorique(), restauration.historique());
        restauration.scenarios().forEach(contexte.scenarios::ajouter);
        restauration.regles().forEach(contexte.regles::ajouter);
        if (prefs.theme() != null) {
            contexte.theme.setTheme("CLAIR".equalsIgnoreCase(prefs.theme()) ? Theme.CLAIR : Theme.SOMBRE);
        }
        if (prefs.langue() != null) {
            contexte.langue.setLangue(Langue.depuis(prefs.langue()));
        }
        contexte.tarifs.stream().filter(t -> t.getNom().equals(prefs.tarif())).findFirst()
                .ifPresent(contexte::setTarif);
        if (prefs.modeAssistant() != null) {
            contexte.assistant.setMode(Assistant.Mode.depuis(prefs.modeAssistant()));
        }
        return contexte;
    }

    /**
     * Photographie tout l'état de l'application, pour le sauvegarder.
     *
     * @return l'état, prêt à être écrit par un {@code DepotEtat}
     */
    public EtatSauvegarde capturer() {
        EtatSauvegarde.Preferences prefs = new EtatSauvegarde.Preferences(theme.getTheme().name(),
                langue.getLangue().getCode(), tarif.getNom(), horloge.getVitesse(), assistant.getMode().name());
        return ConvertisseurEtat.capturer(maison, scenarios.getScenarios(), regles.getRegles(), historique,
                horloge.maintenant(), prefs);
    }

    /**
     * Retourne le service de sauvegarde, s'il a été branché (pas dans les tests d'écran).
     *
     * @return le service, ou {@link Optional#empty()}
     */
    public Optional<ServiceSauvegarde> getSauvegarde() {
        return Optional.ofNullable(sauvegarde);
    }

    /**
     * Branche le service de sauvegarde.
     *
     * @param sauvegarde le service
     */
    public void setSauvegarde(ServiceSauvegarde sauvegarde) {
        this.sauvegarde = sauvegarde;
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

    /**
     * Retourne le gestionnaire de la langue de l'interface (T11.2).
     *
     * @return le gestionnaire de langue
     */
    public GestionnaireLangue getLangue() {
        return langue;
    }

    /**
     * Retourne le bus vu par les écrans : les abonnements passent par un groupe que l'on peut
     * résilier d'un coup quand l'interface est reconstruite (changement de langue).
     *
     * @return le groupe d'abonnements des écrans
     */
    public GroupeAbonnements getBusEcrans() {
        return busEcrans;
    }

    /** Arrête proprement la simulation ; à appeler à la fermeture de l'application. */
    public void arreter() {
        horloge.pause();
        horloge.arreter();
    }
}
