package ma.projet.maisonconnectee.ia.habitude;

import java.util.Objects;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.regle.Regle;

/**
 * Une règle que l'IA propose de créer, avec ce qui la justifie (T8.5).
 *
 * <p>La règle est prête à l'emploi : si l'utilisateur accepte, on l'ajoute telle quelle au moteur
 * de règles de la phase 6.
 *
 * @param titre         la proposition en une ligne, par exemple « Éteindre « Lampe de la cuisine » chaque matin à 9 h »
 * @param justification ce qui a été observé, chiffré
 * @param regle         la règle à créer
 * @param appareil      l'appareil que la règle commande
 * @param operation     ce qu'elle lui fait
 */
public record SuggestionRegle(String titre, String justification, Regle regle, Appareil appareil, Operation operation) {

    /**
     * Vérifie la suggestion.
     *
     * @throws NullPointerException si un champ est {@code null}
     */
    public SuggestionRegle {
        Objects.requireNonNull(titre);
        Objects.requireNonNull(justification);
        Objects.requireNonNull(regle);
        Objects.requireNonNull(appareil);
        Objects.requireNonNull(operation);
    }

    /**
     * Retourne le nom de la règle proposée, qui identifie la suggestion.
     *
     * @return le nom de la règle
     */
    public String nom() {
        return regle.getNom();
    }
}
