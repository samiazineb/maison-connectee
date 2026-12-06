package ma.projet.maisonconnectee.scenario;

import static ma.projet.maisonconnectee.domain.TypeAppareil.CHAUFFAGE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CLIMATISEUR;
import static ma.projet.maisonconnectee.domain.TypeAppareil.LAMPE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.LAMPE_VARIABLE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.VENTILATEUR;
import static ma.projet.maisonconnectee.domain.TypeAppareil.VOLET;

import java.time.LocalTime;
import java.util.List;
import java.util.NoSuchElementException;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.ActionZone;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.action.ReglerConsigneAction;
import ma.projet.maisonconnectee.domain.action.ReglerNiveauAction;
import ma.projet.maisonconnectee.domain.actionneur.LampeVariable;
import ma.projet.maisonconnectee.domain.actionneur.Thermostat;

/**
 * Les scénarios prêts à l'emploi de la maison de démonstration (T5.2).
 *
 * <p>« Bonne nuit » éteint toutes les lampes, ferme les volets, verrouille la porte, arme
 * l'alarme et baisse le chauffage, mais <b>ne touche pas</b> à la prise du réfrigérateur :
 * c'est ce que vérifie la validation de la T5.2.
 */
public final class ScenariosDemo {

    /** Heure du réveil : « Bonjour » se lance tout seul (T5.4). */
    public static final LocalTime HEURE_BONJOUR = LocalTime.of(7, 0);
    /** Heure du coucher : « Bonne nuit » se lance tout seul (T5.4). */
    public static final LocalTime HEURE_BONNE_NUIT = LocalTime.of(23, 0);

    private ScenariosDemo() {
        // Classe utilitaire.
    }

    /**
     * Crée les scénarios d'exemple pour une maison construite par
     * {@link ma.projet.maisonconnectee.domain.MaisonDemo}.
     *
     * @param maison la maison de démonstration
     * @return « Bonjour », « Bonne nuit », « Départ » et « Soirée cinéma »
     */
    public static List<Scenario> creer(Maison maison) {
        Thermostat thermostat = trouver(maison, "Thermostat du salon", Thermostat.class);
        Appareil porte = trouver(maison, "Porte d'entrée", Appareil.class);
        Appareil alarme = trouver(maison, "Alarme", Appareil.class);

        Scenario bonjour = new Scenario("Bonjour")
                .ajouter(new ActionZone(maison, Operation.OUVRIR, VOLET))
                .ajouter(new ReglerConsigneAction<>(thermostat, 21))
                .ajouter(new ActionAppareil(alarme, Operation.ETEINDRE))
                .ajouter(new ActionAppareil(trouver(maison, "Lampe de la cuisine", Appareil.class), Operation.ALLUMER));
        bonjour.setProgrammation(new Programmation(HEURE_BONJOUR, true));

        Scenario bonneNuit = new Scenario("Bonne nuit")
                .ajouter(new ActionZone(maison, Operation.ETEINDRE, LAMPE, LAMPE_VARIABLE))
                .ajouter(new ActionZone(maison, Operation.FERMER, VOLET))
                .ajouter(new ActionAppareil(porte, Operation.VERROUILLER))
                .ajouter(new ActionAppareil(alarme, Operation.ALLUMER))
                .ajouter(new ReglerConsigneAction<>(thermostat, 18));
        bonneNuit.setProgrammation(new Programmation(HEURE_BONNE_NUIT, true));

        Scenario depart = new Scenario("Départ")
                .ajouter(new ActionZone(maison, Operation.ETEINDRE, LAMPE, LAMPE_VARIABLE))
                .ajouter(new ActionZone(maison, Operation.ETEINDRE, CHAUFFAGE, CLIMATISEUR, VENTILATEUR))
                .ajouter(new ActionAppareil(trouver(maison, "Prise TV", Appareil.class), Operation.ETEINDRE))
                .ajouter(new ActionZone(maison, Operation.FERMER, VOLET))
                .ajouter(new ActionAppareil(porte, Operation.VERROUILLER))
                .ajouter(new ActionAppareil(alarme, Operation.ALLUMER))
                .ajouter(new ActionAppareil(trouver(maison, "Caméra de l'entrée", Appareil.class), Operation.ALLUMER));

        Scenario cinema = new Scenario("Soirée cinéma")
                .ajouter(new ReglerNiveauAction<>(trouver(maison, "Plafonnier du salon", LampeVariable.class), 20))
                .ajouter(new ActionAppareil(trouver(maison, "Lampadaire", Appareil.class), Operation.ETEINDRE))
                .ajouter(new ActionAppareil(trouver(maison, "Volet du salon", Appareil.class), Operation.FERMER))
                .ajouter(new ActionAppareil(trouver(maison, "Prise TV", Appareil.class), Operation.ALLUMER));

        return List.of(bonjour, bonneNuit, depart, cinema);
    }

    // Cherche un appareil par son nom dans toute la maison, avec le type attendu.
    private static <T> T trouver(Maison maison, String nom, Class<T> type) {
        return maison.getAppareils().stream()
                .filter(a -> a.getNom().equals(nom))
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appareil introuvable : " + nom));
    }
}
