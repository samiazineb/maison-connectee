package ma.projet.maisonconnectee.scenario;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.action.Action;

/**
 * Un scénario : un nom et une liste d'actions à lancer ensemble, par exemple « Bonne nuit »
 * (T5.1).
 *
 * <p>Pattern <b>Command</b> : chaque élément de la liste est une {@link Action}, peu importe
 * laquelle. Le scénario est lui-même une {@code Action} (« macro-commande ») : on pourrait donc
 * mettre un scénario dans un autre, ou le déclencher depuis une règle (phase 6).
 */
public class Scenario implements Action {

    private String nom;
    private final List<Action> actions = new ArrayList<>();
    // null = non programmé. « volatile » : modifiée par l'interface, lue par le fil de l'horloge.
    private volatile Programmation programmation;

    /**
     * Crée un scénario vide.
     *
     * @param nom nom du scénario, non vide
     */
    public Scenario(String nom) {
        setNom(nom);
    }

    /**
     * Ajoute une action à la fin du scénario.
     *
     * @param action l'action à ajouter
     * @return ce scénario, pour enchaîner les ajouts : {@code s.ajouter(a1).ajouter(a2)}
     * @throws IllegalArgumentException si on essaie d'ajouter le scénario à lui-même
     */
    public Scenario ajouter(Action action) {
        Objects.requireNonNull(action, "L'action est obligatoire");
        if (action == this) {
            throw new IllegalArgumentException("Un scénario ne peut pas se contenir lui-même");
        }
        actions.add(action);
        return this;
    }

    /**
     * Retire une action du scénario.
     *
     * @param action l'action à retirer
     * @return {@code true} si elle était présente
     */
    public boolean retirer(Action action) {
        return actions.remove(action);
    }

    /**
     * Exécute toutes les actions, dans l'ordre (T5.2).
     *
     * <p>Si une action échoue, les suivantes sont <b>quand même</b> exécutées : un appareil
     * retiré de la maison ne doit pas empêcher d'éteindre les autres. Les échecs sont
     * rassemblés dans le bilan.
     *
     * @return le bilan de l'exécution
     */
    public ResultatExecution lancer() {
        int reussies = 0;
        List<String> erreurs = new ArrayList<>();
        for (Action action : List.copyOf(actions)) {
            try {
                action.executer();
                reussies++;
            } catch (RuntimeException e) {
                erreurs.add(action.decrire() + " : " + e.getMessage());
            }
        }
        return new ResultatExecution(reussies, erreurs);
    }

    /** Exécute le scénario (version {@link Action}, sans bilan). */
    @Override
    public void executer() {
        lancer();
    }

    @Override
    public String decrire() {
        return "Lancer le scénario « " + nom + " »";
    }

    /** Tous les appareils visés par les actions du scénario (phase 6). */
    @Override
    public Set<Appareil> getAppareilsVises() {
        Set<Appareil> appareils = new LinkedHashSet<>();
        for (Action action : List.copyOf(actions)) {
            appareils.addAll(action.getAppareilsVises());
        }
        return Collections.unmodifiableSet(appareils);
    }

    /**
     * Retourne les actions du scénario, dans l'ordre d'exécution.
     *
     * @return une liste non modifiable
     */
    public List<Action> getActions() {
        return Collections.unmodifiableList(actions);
    }

    /**
     * Retourne le nom du scénario.
     *
     * @return le nom
     */
    public String getNom() {
        return nom;
    }

    /**
     * Renomme le scénario.
     *
     * @param nom nouveau nom, non vide
     */
    public final void setNom(String nom) {
        Objects.requireNonNull(nom, "Le nom est obligatoire");
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du scénario ne peut pas être vide");
        }
        this.nom = nom.strip();
    }

    /**
     * Retourne la programmation horaire du scénario (T5.4).
     *
     * @return la programmation, ou vide si le scénario n'est pas programmé
     */
    public Optional<Programmation> getProgrammation() {
        return Optional.ofNullable(programmation);
    }

    /**
     * Programme le scénario à une heure, ou retire sa programmation.
     *
     * @param programmation la programmation, ou {@code null} pour la retirer
     */
    public void setProgrammation(Programmation programmation) {
        this.programmation = programmation;
    }

    @Override
    public String toString() {
        return nom + " (" + actions.size() + " action(s))";
    }
}
