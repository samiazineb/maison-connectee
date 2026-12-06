package ma.projet.maisonconnectee.regle.condition;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Condition vraie quand une autre condition est vraie <b>sans interruption depuis une certaine
 * durée</b> : « aucun mouvement depuis 10 min » (T6.2).
 *
 * <p>Sans elle, une règle « éteindre la lampe s'il n'y a personne » éteindrait la lampe au premier
 * instant sans mouvement, même si quelqu'un est encore là. Avec elle, la maison attend que le
 * couloir soit vide depuis 10 minutes, comme une vraie minuterie.
 *
 * <p><b>Pattern Décorateur :</b> elle « enveloppe » une condition existante pour lui ajouter une
 * durée, sans la modifier. Elle mémorise l'instant où la condition enveloppée est devenue vraie
 * (c'est la seule condition qui garde un état).
 */
public class ConditionDepuis implements Condition {

    private final Condition condition;
    private final Duration duree;
    private LocalDateTime vraieDepuis; // null tant que la condition enveloppée est fausse

    /**
     * Crée la condition « condition vraie depuis au moins cette durée ».
     *
     * @param condition la condition enveloppée
     * @param duree     la durée minimale, strictement positive
     * @throws NullPointerException     si la condition ou la durée est {@code null}
     * @throws IllegalArgumentException si la durée est nulle ou négative
     */
    public ConditionDepuis(Condition condition, Duration duree) {
        this.condition = Objects.requireNonNull(condition, "La condition est obligatoire");
        this.duree = Objects.requireNonNull(duree, "La durée est obligatoire");
        if (duree.isZero() || duree.isNegative()) {
            throw new IllegalArgumentException("La durée doit être strictement positive : " + duree);
        }
    }

    /**
     * Vraie si la condition enveloppée est vraie depuis au moins la durée demandée. Évaluer
     * plusieurs fois au même instant donne toujours le même résultat.
     */
    @Override
    public synchronized boolean estVerifiee(LocalDateTime instant) {
        Objects.requireNonNull(instant, "L'instant est obligatoire");
        if (!condition.estVerifiee(instant)) {
            vraieDepuis = null;
            return false;
        }
        if (vraieDepuis == null || instant.isBefore(vraieDepuis)) {
            vraieDepuis = instant; // elle vient de devenir vraie
        }
        return !instant.isBefore(vraieDepuis.plus(duree));
    }

    @Override
    public String decrire() {
        return ConditionComposee.decrireDans(condition) + " depuis " + formater(duree);
    }

    /**
     * Retourne la condition enveloppée.
     *
     * @return la condition
     */
    public Condition getCondition() {
        return condition;
    }

    /**
     * Retourne la durée minimale.
     *
     * @return la durée
     */
    public Duration getDuree() {
        return duree;
    }

    @Override
    public String toString() {
        return decrire();
    }

    // 10 min, 1 h, 1 h 30
    static String formater(Duration duree) {
        long minutes = duree.toMinutes();
        if (minutes < 60) {
            return minutes + " min";
        }
        long heures = minutes / 60;
        long reste = minutes % 60;
        return reste == 0 ? heures + " h" : heures + " h " + String.format("%02d", reste);
    }
}
