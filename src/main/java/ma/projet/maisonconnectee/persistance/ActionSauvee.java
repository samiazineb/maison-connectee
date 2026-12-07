package ma.projet.maisonconnectee.persistance;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;

/**
 * Une action d'un scénario ou d'une règle, dans le fichier de sauvegarde (T11.1).
 *
 * <p>Interface <b>scellée</b> ({@code sealed}) : elle n'a que les cinq variantes ci-dessous.
 * Dans le fichier, le champ {@code "type"} indique laquelle (par exemple
 * {@code {"type": "appareil", "appareil": 12, "operation": "ALLUMER"}}), ce qui permet à Jackson
 * de recréer le bon record ; et quand on reconstruit l'action, le {@code switch} du
 * {@link ConvertisseurEtat} est vérifié par le compilateur : aucune variante ne peut être oubliée.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ActionSauvee.SurAppareil.class, name = "appareil"),
        @JsonSubTypes.Type(value = ActionSauvee.SurZone.class, name = "zone"),
        @JsonSubTypes.Type(value = ActionSauvee.Niveau.class, name = "niveau"),
        @JsonSubTypes.Type(value = ActionSauvee.Consigne.class, name = "consigne"),
        @JsonSubTypes.Type(value = ActionSauvee.LancerScenario.class, name = "scenario")
})
public sealed interface ActionSauvee {

    /**
     * Allumer, éteindre, ouvrir… un appareil.
     *
     * @param appareil  numéro de l'appareil
     * @param operation l'opération
     */
    record SurAppareil(int appareil, Operation operation) implements ActionSauvee {
    }

    /**
     * Une opération sur tous les appareils d'une pièce ou de la maison.
     *
     * @param piece     nom de la pièce, ou {@code null} pour toute la maison
     * @param operation l'opération
     * @param types     les types concernés, ou {@code null} pour tous
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record SurZone(String piece, Operation operation, List<TypeAppareil> types) implements ActionSauvee {
    }

    /**
     * Régler l'intensité, la vitesse ou l'ouverture d'un appareil.
     *
     * @param appareil numéro de l'appareil
     * @param niveau   le niveau, de 0 à 100
     */
    record Niveau(int appareil, int niveau) implements ActionSauvee {
    }

    /**
     * Régler la consigne d'un appareil (thermostat…).
     *
     * @param appareil numéro de l'appareil
     * @param consigne la consigne
     */
    record Consigne(int appareil, double consigne) implements ActionSauvee {
    }

    /**
     * Lancer un scénario.
     *
     * @param scenario nom du scénario
     */
    record LancerScenario(String scenario) implements ActionSauvee {
    }
}
