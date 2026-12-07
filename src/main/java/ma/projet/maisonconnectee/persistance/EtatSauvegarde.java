package ma.projet.maisonconnectee.persistance;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.regle.Priorite;

/**
 * Tout l'état de l'application, tel qu'il est écrit dans le fichier de sauvegarde (T11.1).
 *
 * <p>Ce sont des <b>objets de transfert</b> (DTO) : de simples records, sans comportement, qui
 * ne contiennent que des textes, des nombres et des listes. Le domaine (maison, règles…) reste
 * libre d'évoluer : seul {@link ConvertisseurEtat} fait le lien entre les deux. Les appareils
 * sont désignés par un numéro ({@code ref}) propre au fichier ; les instants et heures sont
 * écrits au format ISO ({@code 2026-12-07T21:30}, {@code 07:00}).
 *
 * @param version           version du format, pour pouvoir le faire évoluer
 * @param enregistreLe      date réelle de la sauvegarde
 * @param instant           heure simulée au moment de la sauvegarde
 * @param preferences       thème, langue, tarif, vitesse et moteur de l'assistant
 * @param nomMaison         nom de la maison
 * @param pieces            les pièces et leurs appareils
 * @param scenarios         les scénarios
 * @param regles            les règles d'automatisation
 * @param origineHistorique début de l'historique de consommation
 * @param historique        l'énergie de chaque appareil, créneau de 5 minutes par créneau
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EtatSauvegarde(int version, String enregistreLe, String instant, Preferences preferences,
                             String nomMaison, List<PieceSauvee> pieces, List<ScenarioSauve> scenarios,
                             List<RegleSauvee> regles, String origineHistorique, List<CreneauSauve> historique) {

    /** Version actuelle du format du fichier. */
    public static final int VERSION = 1;

    /** Les listes absentes du fichier deviennent des listes vides. */
    public EtatSauvegarde {
        pieces = pieces == null ? List.of() : List.copyOf(pieces);
        scenarios = scenarios == null ? List.of() : List.copyOf(scenarios);
        regles = regles == null ? List.of() : List.copyOf(regles);
        historique = historique == null ? List.of() : List.copyOf(historique);
    }

    /**
     * Préférences de l'utilisateur.
     *
     * @param theme         {@code SOMBRE} ou {@code CLAIR}
     * @param langue        code de la langue ({@code fr}, {@code en}, {@code ar})
     * @param tarif         nom du tarif choisi
     * @param vitesse       vitesse de la simulation
     * @param modeAssistant moteur de l'assistant ({@code AUTOMATIQUE}, {@code LOCAL}, {@code CLAUDE})
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Preferences(String theme, String langue, String tarif, int vitesse, String modeAssistant) {
    }

    /**
     * Une pièce et ses appareils.
     *
     * @param nom       nom de la pièce
     * @param appareils ses appareils
     */
    public record PieceSauvee(String nom, List<AppareilSauve> appareils) {

        /** Une liste absente devient une liste vide. */
        public PieceSauvee {
            appareils = appareils == null ? List.of() : List.copyOf(appareils);
        }
    }

    /**
     * Un appareil et son état. Les champs qui ne concernent pas son type restent vides.
     *
     * @param ref         numéro de l'appareil dans le fichier
     * @param type        type de l'appareil
     * @param nom         nom de l'appareil
     * @param allume      allumé ou éteint (actionneurs)
     * @param energieKwh  compteur d'énergie consommée
     * @param niveau      intensité, vitesse ou ouverture (appareils variables)
     * @param consigne    consigne (thermostat, chauffage, climatiseur)
     * @param verrouillee état de la serrure
     * @param mesure      dernière mesure (capteur numérique)
     * @param detection   dernière détection (capteur binaire)
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AppareilSauve(int ref, TypeAppareil type, String nom, boolean allume, double energieKwh,
                                Integer niveau, Double consigne, Boolean verrouillee, Double mesure,
                                Boolean detection) {
    }

    /**
     * Un scénario.
     *
     * @param nom     nom du scénario
     * @param actions ses actions, dans l'ordre
     * @param heure   heure de déclenchement automatique ({@code HH:mm}), ou {@code null}
     * @param active  la programmation est-elle active ?
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ScenarioSauve(String nom, List<ActionSauvee> actions, String heure, Boolean active) {

        /** Une liste absente devient une liste vide. */
        public ScenarioSauve {
            actions = actions == null ? List.of() : List.copyOf(actions);
        }
    }

    /**
     * Une règle d'automatisation et ses statistiques.
     *
     * @param nom                  nom de la règle
     * @param condition            la condition (SI)
     * @param action               l'action (ALORS)
     * @param priorite             sa priorité
     * @param antiRebondSecondes   délai d'anti-rebond
     * @param active               activée ou non
     * @param declenchements       nombre de déclenchements
     * @param dernierDeclenchement dernier déclenchement, ou {@code null}
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RegleSauvee(String nom, ConditionSauvee condition, ActionSauvee action, Priorite priorite,
                              long antiRebondSecondes, boolean active, int declenchements,
                              String dernierDeclenchement) {
    }

    /**
     * Un créneau de 5 minutes de l'historique de consommation.
     *
     * @param debut    début du créneau
     * @param energies énergie (kWh) de chaque appareil, par numéro d'appareil
     */
    public record CreneauSauve(String debut, Map<Integer, Double> energies) {

        /** Une table absente devient une table vide. */
        public CreneauSauve {
            energies = energies == null ? Map.of() : Map.copyOf(energies);
        }
    }
}
