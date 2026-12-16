package ma.projet.maisonconnectee.persistance.bd;

import java.time.LocalTime;

import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.regle.condition.Comparateur;

/**
 * Une ligne de la table {@code condition_regle} : un nœud de l'arbre des conditions d'une
 * règle. Les champs remplis dépendent du {@link Type}.
 *
 * @param id          le numéro (0 avant insertion)
 * @param regleId     la règle à laquelle appartient la condition
 * @param parentId    la condition qui la contient, ou {@code null} pour la racine
 * @param ordre       la position parmi ses sœurs
 * @param type        le type de condition
 * @param appareilId  le capteur ou l'appareil observé (SEUIL, DETECTION, ETAT)
 * @param comparateur la comparaison (SEUIL)
 * @param seuil       la valeur de comparaison (SEUIL)
 * @param attendue    la détection attendue (DETECTION)
 * @param etat        l'état attendu (ETAT)
 * @param heureDebut  le début de la plage (HEURE)
 * @param heureFin    la fin de la plage (HEURE)
 * @param secondes    la durée pendant laquelle la condition doit rester vraie (DEPUIS)
 */
public record ConditionEntite(int id, int regleId, Integer parentId, int ordre, Type type, Integer appareilId,
                              Comparateur comparateur, Double seuil, Boolean attendue, EtatAppareil etat,
                              LocalTime heureDebut, LocalTime heureFin, Long secondes) {

    /** Les sortes de conditions : composées (ET, OU, NON, DEPUIS) ou simples. */
    public enum Type {
        /** Toutes les conditions filles sont vraies. */
        ET,
        /** Au moins une condition fille est vraie. */
        OU,
        /** La condition fille est fausse. */
        NON,
        /** La condition fille est vraie depuis un certain temps. */
        DEPUIS,
        /** La mesure d'un capteur dépasse un seuil. */
        SEUIL,
        /** Un capteur détecte (ou non) quelque chose. */
        DETECTION,
        /** Un appareil est allumé ou éteint. */
        ETAT,
        /** L'heure simulée est dans une plage. */
        HEURE
    }
}
