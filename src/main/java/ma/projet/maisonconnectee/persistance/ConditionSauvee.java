package ma.projet.maisonconnectee.persistance;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.regle.condition.Comparateur;

/**
 * La condition d'une règle, dans le fichier de sauvegarde (T11.1).
 *
 * <p>Comme les conditions du moteur de règles (pattern <b>Composite</b>), elle forme un arbre :
 * {@link Et}, {@link Ou}, {@link Non} et {@link Depuis} contiennent d'autres conditions. Le champ
 * {@code "type"} du fichier dit quelle variante lire (interface <b>scellée</b>, voir
 * {@link ActionSauvee}).
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ConditionSauvee.Et.class, name = "et"),
        @JsonSubTypes.Type(value = ConditionSauvee.Ou.class, name = "ou"),
        @JsonSubTypes.Type(value = ConditionSauvee.Non.class, name = "non"),
        @JsonSubTypes.Type(value = ConditionSauvee.Depuis.class, name = "depuis"),
        @JsonSubTypes.Type(value = ConditionSauvee.Heure.class, name = "heure"),
        @JsonSubTypes.Type(value = ConditionSauvee.Seuil.class, name = "seuil"),
        @JsonSubTypes.Type(value = ConditionSauvee.Detection.class, name = "detection"),
        @JsonSubTypes.Type(value = ConditionSauvee.EtatDe.class, name = "etat")
})
public sealed interface ConditionSauvee {

    /**
     * Toutes les conditions doivent être vraies.
     *
     * @param conditions au moins deux conditions
     */
    record Et(List<ConditionSauvee> conditions) implements ConditionSauvee {
    }

    /**
     * Au moins une condition doit être vraie.
     *
     * @param conditions au moins deux conditions
     */
    record Ou(List<ConditionSauvee> conditions) implements ConditionSauvee {
    }

    /**
     * La condition doit être fausse.
     *
     * @param condition la condition inversée
     */
    record Non(ConditionSauvee condition) implements ConditionSauvee {
    }

    /**
     * La condition doit être vraie depuis une certaine durée.
     *
     * @param condition la condition
     * @param secondes  la durée
     */
    record Depuis(ConditionSauvee condition, long secondes) implements ConditionSauvee {
    }

    /**
     * Une plage horaire.
     *
     * @param debut début ({@code HH:mm})
     * @param fin   fin ({@code HH:mm})
     */
    record Heure(String debut, String fin) implements ConditionSauvee {
    }

    /**
     * La mesure d'un capteur comparée à un seuil.
     *
     * @param capteur     numéro du capteur
     * @param comparateur {@code SUPERIEUR}, {@code INFERIEUR}…
     * @param seuil       le seuil
     */
    record Seuil(int capteur, Comparateur comparateur, double seuil) implements ConditionSauvee {
    }

    /**
     * Un capteur binaire (mouvement, ouverture, fumée) qui détecte ou non.
     *
     * @param capteur   numéro du capteur
     * @param attendue  détection attendue
     */
    record Detection(int capteur, boolean attendue) implements ConditionSauvee {
    }

    /**
     * Un appareil allumé ou éteint.
     *
     * @param appareil numéro de l'appareil
     * @param etat     l'état attendu
     */
    record EtatDe(int appareil, EtatAppareil etat) implements ConditionSauvee {
    }
}
