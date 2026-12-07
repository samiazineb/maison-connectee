package ma.projet.maisonconnectee.regle;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.regle.condition.Condition;

/**
 * Une règle d'automatisation « SI condition ALORS action » (T6.1), par exemple
 * « SI mouvement dans le couloir la nuit ALORS allumer la lampe du couloir ».
 *
 * <p>Elle assemble deux patterns déjà en place :
 * <ul>
 *   <li>la partie <b>SI</b> est une {@link Condition} (patterns Strategy et Composite, T6.2) ;</li>
 *   <li>la partie <b>ALORS</b> est une {@link Action} de la phase 5 (pattern Command) : un appareil,
 *       une pièce, toute la maison, ou même un scénario entier.</li>
 * </ul>
 * La règle ne sait pas quelle sorte de condition ni quelle sorte d'action elle contient : elle
 * appelle seulement {@code estVerifiee()} et {@code executer()} (polymorphisme).
 *
 * <p><b>Quand agit-elle ?</b> Le {@link MoteurRegles} l'évalue à chaque battement de l'horloge
 * (T6.3). Elle agit <b>quand sa condition devient vraie</b> (« front montant »), et non à chaque
 * battement tant qu'elle reste vraie : sinon elle rallumerait la lampe toutes les minutes, même
 * juste après que l'utilisateur l'a éteinte. Pour agir de nouveau, sa condition doit redevenir
 * fausse puis vraie. Enfin, après avoir agi, elle attend au moins son délai d'<b>anti-rebond</b>
 * avant de pouvoir agir encore (T6.5).
 */
public class Regle {

    /** Délai d'anti-rebond par défaut : 5 minutes simulées. */
    public static final Duration DELAI_PAR_DEFAUT = Duration.ofMinutes(5);

    private final String nom;
    private final Condition condition;
    private final Action action;
    private final Priorite priorite;
    private final Duration antiRebond;

    // « volatile » : écrits par un fil (interface ou horloge), lus par l'autre.
    private volatile boolean active = true;
    private volatile LocalDateTime dernierDeclenchement; // null = jamais déclenchée
    private volatile int nombreDeclenchements;
    private volatile RegleBloqueeEvenement blocage;     // null = pas en attente
    // Vrai quand la règle pourra agir au prochain passage de sa condition à vrai.
    private boolean armee = true;

    /**
     * Crée une règle de priorité normale, avec le délai d'anti-rebond par défaut (5 min).
     *
     * @param nom       nom de la règle, non vide
     * @param condition la partie SI
     * @param action    la partie ALORS
     * @throws NullPointerException     si un paramètre est {@code null}
     * @throws IllegalArgumentException si le nom est vide
     */
    public Regle(String nom, Condition condition, Action action) {
        this(nom, condition, action, Priorite.NORMALE, DELAI_PAR_DEFAUT);
    }

    /**
     * Crée une règle.
     *
     * @param nom        nom de la règle, non vide
     * @param condition  la partie SI
     * @param action     la partie ALORS
     * @param priorite   sa priorité en cas de conflit avec une autre règle (T6.5)
     * @param antiRebond délai minimal entre deux déclenchements, positif ou nul
     * @throws NullPointerException     si un paramètre est {@code null}
     * @throws IllegalArgumentException si le nom est vide ou le délai négatif
     */
    public Regle(String nom, Condition condition, Action action, Priorite priorite, Duration antiRebond) {
        Objects.requireNonNull(nom, "Le nom est obligatoire");
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la règle ne peut pas être vide");
        }
        this.nom = nom.strip();
        this.condition = Objects.requireNonNull(condition, "La condition (SI) est obligatoire");
        this.action = Objects.requireNonNull(action, "L'action (ALORS) est obligatoire");
        this.priorite = Objects.requireNonNull(priorite, "La priorité est obligatoire");
        this.antiRebond = Objects.requireNonNull(antiRebond, "Le délai d'anti-rebond est obligatoire");
        if (antiRebond.isNegative()) {
            throw new IllegalArgumentException("Le délai d'anti-rebond ne peut pas être négatif : " + antiRebond);
        }
    }

    // ----- Utilisé par le moteur de règles, à chaque battement -----

    /**
     * Évalue la condition et indique si la règle doit agir maintenant : condition vraie, règle
     * active, armée (la condition vient de devenir vraie) et hors délai d'anti-rebond.
     *
     * <p>Le moteur l'appelle aussi pour les règles désactivées : ainsi une condition qui mesure une
     * durée (« aucun mouvement depuis 10 min ») reste à jour.
     */
    synchronized boolean veutAgir(LocalDateTime instant) {
        if (!condition.estVerifiee(instant)) {
            armee = true; // elle pourra agir au prochain passage de la condition à vrai
            blocage = null;
            return false;
        }
        return active && armee && !estEnAntiRebond(instant);
    }

    /** Note le déclenchement, juste avant que le moteur exécute l'action. */
    synchronized void noterDeclenchement(LocalDateTime instant) {
        armee = false;
        blocage = null;
        dernierDeclenchement = instant;
        nombreDeclenchements++;
    }

    /**
     * Met la règle en attente (T6.5). Elle reste armée : elle réessaiera au prochain battement.
     *
     * @return {@code true} si c'est une nouvelle attente (autre règle ou autre appareil qu'avant)
     */
    synchronized boolean noterBlocage(RegleBloqueeEvenement evenement) {
        RegleBloqueeEvenement precedent = blocage;
        blocage = evenement;
        return precedent == null || precedent.bloquante() != evenement.bloquante()
                || !precedent.appareil().equals(evenement.appareil());
    }

    // ----- Consultation -----

    /**
     * Indique si la règle a agi trop récemment pour agir de nouveau (T6.5).
     *
     * @param instant l'instant simulé
     * @return {@code true} si son dernier déclenchement date de moins que son délai d'anti-rebond
     */
    public boolean estEnAntiRebond(LocalDateTime instant) {
        LocalDateTime dernier = dernierDeclenchement;
        return dernier != null && instant.isBefore(dernier.plus(antiRebond));
    }

    /**
     * Décrit la règle en français.
     *
     * @return par exemple {@code "SI « Mouvement couloir » : mouvement détecté ALORS Allumer « Lampe du couloir »"}
     */
    public String decrire() {
        return "SI " + condition.decrire() + " ALORS " + action.decrire();
    }

    /**
     * Retourne le nom de la règle.
     *
     * @return le nom
     */
    public String getNom() {
        return nom;
    }

    /**
     * Retourne la partie SI.
     *
     * @return la condition
     */
    public Condition getCondition() {
        return condition;
    }

    /**
     * Retourne la partie ALORS.
     *
     * @return l'action
     */
    public Action getAction() {
        return action;
    }

    /**
     * Retourne la priorité de la règle.
     *
     * @return la priorité
     */
    public Priorite getPriorite() {
        return priorite;
    }

    /**
     * Retourne le délai minimal entre deux déclenchements.
     *
     * @return le délai d'anti-rebond
     */
    public Duration getAntiRebond() {
        return antiRebond;
    }

    /**
     * Indique si la règle est active.
     *
     * @return {@code false} si l'utilisateur l'a désactivée
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Active ou désactive la règle, sans la supprimer. Réactivée, elle agit au prochain battement
     * si sa condition est déjà vraie.
     *
     * @param active {@code true} pour l'activer
     */
    public synchronized void setActive(boolean active) {
        this.active = active;
        if (active) {
            armee = true;
        } else {
            blocage = null;
        }
    }

    /**
     * Retourne l'instant du dernier déclenchement.
     *
     * @return l'instant simulé, ou vide si la règle n'a jamais agi
     */
    public Optional<LocalDateTime> getDernierDeclenchement() {
        return Optional.ofNullable(dernierDeclenchement);
    }

    /**
     * Retourne le nombre de fois où la règle a agi.
     *
     * @return le nombre de déclenchements
     */
    public int getNombreDeclenchements() {
        return nombreDeclenchements;
    }

    /**
     * Remet les statistiques d'une règle rechargée depuis une sauvegarde (T11.1).
     *
     * @param nombre  le nombre de déclenchements déjà comptés (positif ou nul)
     * @param dernier le dernier déclenchement, ou {@code null} si elle n'a jamais agi
     * @throws IllegalArgumentException si le nombre est négatif
     */
    public synchronized void restaurerStatistiques(int nombre, LocalDateTime dernier) {
        if (nombre < 0) {
            throw new IllegalArgumentException("Le nombre de déclenchements ne peut pas être négatif : " + nombre);
        }
        this.nombreDeclenchements = nombre;
        this.dernierDeclenchement = dernier;
    }

    /**
     * Indique si la règle attend qu'un appareil soit libéré par une autre règle (T6.5).
     *
     * @return l'attente en cours, ou vide si la règle n'attend pas
     */
    public Optional<RegleBloqueeEvenement> getBlocage() {
        return Optional.ofNullable(blocage);
    }

    @Override
    public String toString() {
        return nom + " : " + decrire();
    }
}
