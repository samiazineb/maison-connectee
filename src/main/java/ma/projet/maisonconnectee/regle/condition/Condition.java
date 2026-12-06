package ma.projet.maisonconnectee.regle.condition;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Condition d'une règle d'automatisation : la partie « SI ... » de « SI ... ALORS ... »
 * (T6.1 et T6.2).
 *
 * <p><b>Pattern Strategy :</b> chaque sorte de condition est une classe qui implémente cette
 * interface à sa façon :
 * <ul>
 *   <li>{@link ConditionSeuil} : la mesure d'un capteur dépasse un seuil (« température &gt; 26 °C ») ;</li>
 *   <li>{@link ConditionHeure} : l'heure simulée est dans une plage (« entre 22:00 et 06:00 ») ;</li>
 *   <li>{@link ConditionEtatAppareil} : un appareil est allumé ou éteint ;</li>
 *   <li>{@link ConditionDetection} : un capteur détecte quelque chose (mouvement, ouverture, fumée).</li>
 * </ul>
 * Le moteur de règles (T6.3) les évaluera toutes de la même façon, sans connaître leur classe
 * exacte (<b>polymorphisme</b>). Pour ajouter une nouvelle sorte de condition, il suffit d'écrire
 * une nouvelle classe : le moteur ne change pas (principe ouvert/fermé de SOLID).
 *
 * <p><b>Pattern Composite :</b> les conditions se combinent avec {@link #et(Condition)},
 * {@link #ou(Condition)} et {@link #non()}. Le résultat est lui-même une condition :
 * « mouvement ET nuit » s'utilise exactement comme « mouvement ». Enfin {@link #depuis(Duration)}
 * exige qu'une condition dure (« aucun mouvement depuis 10 min », pattern Décorateur).
 */
public interface Condition {

    /**
     * Évalue la condition.
     *
     * @param instant l'heure simulée actuelle (utilisée par les conditions horaires)
     * @return {@code true} si la condition est remplie à cet instant
     */
    boolean estVerifiee(LocalDateTime instant);

    /**
     * Décrit la condition en français, pour l'afficher dans l'écran des règles (T6.4).
     *
     * @return par exemple {@code "« Température salon » > 26 °C"}
     */
    String decrire();

    /**
     * Combine cette condition avec une autre : les deux doivent être remplies.
     *
     * @param autre la seconde condition
     * @return la condition « cette condition ET l'autre »
     * @throws NullPointerException si l'autre condition est {@code null}
     */
    default Condition et(Condition autre) {
        return new ConditionEt(this, autre);
    }

    /**
     * Combine cette condition avec une autre : il suffit que l'une des deux soit remplie.
     *
     * @param autre la seconde condition
     * @return la condition « cette condition OU l'autre »
     * @throws NullPointerException si l'autre condition est {@code null}
     */
    default Condition ou(Condition autre) {
        return new ConditionOu(this, autre);
    }

    /**
     * Inverse cette condition.
     *
     * @return la condition « NON cette condition »
     */
    default Condition non() {
        return new ConditionNon(this);
    }

    /**
     * Exige que cette condition soit vraie sans interruption depuis une durée.
     *
     * @param duree la durée minimale, strictement positive
     * @return la condition « cette condition depuis cette durée », par exemple
     *         « aucun mouvement depuis 10 min »
     */
    default Condition depuis(Duration duree) {
        return new ConditionDepuis(this, duree);
    }
}
