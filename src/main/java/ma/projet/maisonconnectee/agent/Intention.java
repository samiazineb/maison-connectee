package ma.projet.maisonconnectee.agent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Un appel d'outil prévu : l'identifiant de l'outil et ses arguments (T9.2).
 *
 * <p>Le parseur local transforme une phrase en une ou plusieurs intentions, que l'agent exécute
 * ensuite avec le {@link CatalogueActions}. Une intention est un objet immuable : pour la
 * compléter (« Dans quelle pièce ? » → « le salon »), on en crée une nouvelle avec
 * {@link #avec(String, Object)}.
 *
 * @param outil     l'identifiant de l'outil, par exemple {@code "allumer"}
 * @param arguments les arguments, par nom
 */
public record Intention(String outil, Map<String, Object> arguments) {

    /** Copie les arguments (en gardant leur ordre). */
    public Intention {
        Objects.requireNonNull(outil);
        arguments = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }

    /**
     * Crée une intention sans argument.
     *
     * @param outil l'identifiant de l'outil
     * @return l'intention
     */
    public static Intention de(String outil) {
        return new Intention(outil, Map.of());
    }

    /**
     * Retourne une copie avec un argument en plus (ou remplacé).
     *
     * @param nom    le nom de l'argument
     * @param valeur sa valeur ; {@code null} ne change rien
     * @return la nouvelle intention
     */
    public Intention avec(String nom, Object valeur) {
        if (valeur == null) {
            return this;
        }
        Map<String, Object> copie = new LinkedHashMap<>(arguments);
        copie.put(nom, valeur);
        return new Intention(outil, copie);
    }
}
