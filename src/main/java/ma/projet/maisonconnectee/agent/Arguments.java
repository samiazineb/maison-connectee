package ma.projet.maisonconnectee.agent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Les arguments d'un appel d'outil, par nom (T9.1).
 *
 * <p>Ils viennent soit du parseur local (T9.2), soit de Claude (T9.3), qui envoie du JSON :
 * un nombre peut donc arriver sous forme de texte ({@code "22"}), et inversement. Cette classe
 * <b>encapsule</b> ces conversions : un outil demande simplement {@code nombre("niveau")}.
 */
public final class Arguments {

    private final Map<String, Object> valeurs;

    /**
     * Crée les arguments.
     *
     * @param valeurs les valeurs par nom ; les valeurs {@code null} ou vides sont ignorées
     */
    public Arguments(Map<String, ?> valeurs) {
        Map<String, Object> copie = new LinkedHashMap<>();
        valeurs.forEach((nom, valeur) -> {
            if (valeur != null && !String.valueOf(valeur).isBlank()) {
                copie.put(nom, valeur);
            }
        });
        this.valeurs = Collections.unmodifiableMap(copie);
    }

    /**
     * Retourne un argument texte.
     *
     * @param nom le nom du paramètre
     * @return sa valeur, ou {@link Optional#empty()} s'il est absent
     */
    public Optional<String> texte(String nom) {
        return Optional.ofNullable(valeurs.get(nom)).map(String::valueOf).map(String::strip);
    }

    /**
     * Retourne un argument nombre ({@code 21}, {@code 21.5}, {@code "21,5"}...).
     *
     * @param nom le nom du paramètre
     * @return sa valeur, ou vide s'il est absent
     * @throws ArgumentInvalideException si la valeur n'est pas un nombre
     */
    public OptionalDouble nombre(String nom) {
        Object valeur = valeurs.get(nom);
        if (valeur == null) {
            return OptionalDouble.empty();
        }
        if (valeur instanceof Number n) {
            return OptionalDouble.of(n.doubleValue());
        }
        try {
            return OptionalDouble.of(Double.parseDouble(String.valueOf(valeur).replace(',', '.').replace("%", "").strip()));
        } catch (NumberFormatException e) {
            throw new ArgumentInvalideException("« " + valeur + " » n'est pas un nombre (paramètre " + nom + ")");
        }
    }

    /**
     * Retourne un nombre obligatoire.
     *
     * @param nom le nom du paramètre
     * @return sa valeur
     * @throws ArgumentInvalideException s'il manque
     */
    public double nombreObligatoire(String nom) {
        return nombre(nom).orElseThrow(() -> new ArgumentInvalideException("Il manque le paramètre « " + nom + " »"));
    }

    /**
     * Retourne toutes les valeurs, pour l'affichage.
     *
     * @return une vue non modifiable
     */
    public Map<String, Object> enMap() {
        return valeurs;
    }

    @Override
    public String toString() {
        return valeurs.toString();
    }
}
