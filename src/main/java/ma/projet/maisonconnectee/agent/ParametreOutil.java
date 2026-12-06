package ma.projet.maisonconnectee.agent;

import java.util.List;
import java.util.Objects;

/**
 * Un paramètre d'un {@link OutilAgent} : son nom, son type, à quoi il sert (T9.1).
 *
 * <p>Ces informations servent deux fois : à vérifier les arguments reçus, et à décrire l'outil
 * à Claude (schéma JSON de son <i>function calling</i>, T9.3).
 *
 * @param nom         nom du paramètre, par exemple {@code "piece"}
 * @param type        texte ou nombre
 * @param description phrase qui explique le paramètre (lue par Claude)
 * @param obligatoire {@code true} si l'outil ne peut pas s'en passer
 * @param valeurs     valeurs permises pour un texte (vide = texte libre)
 * @param min         valeur minimale d'un nombre
 * @param max         valeur maximale d'un nombre
 */
public record ParametreOutil(String nom, Type type, String description, boolean obligatoire,
                             List<String> valeurs, double min, double max) {

    /** Les types de paramètres. */
    public enum Type {
        /** Une chaîne de caractères. */
        TEXTE,
        /** Un nombre, éventuellement à virgule. */
        NOMBRE
    }

    /** Vérifie et copie les valeurs. */
    public ParametreOutil {
        Objects.requireNonNull(nom);
        Objects.requireNonNull(type);
        Objects.requireNonNull(description);
        valeurs = List.copyOf(valeurs);
    }

    /**
     * Crée un paramètre texte libre.
     *
     * @param nom         nom du paramètre
     * @param description à quoi il sert
     * @param obligatoire s'il est obligatoire
     * @return le paramètre
     */
    public static ParametreOutil texte(String nom, String description, boolean obligatoire) {
        return new ParametreOutil(nom, Type.TEXTE, description, obligatoire, List.of(), 0, 0);
    }

    /**
     * Crée un paramètre texte limité à quelques valeurs.
     *
     * @param nom         nom du paramètre
     * @param description à quoi il sert
     * @param obligatoire s'il est obligatoire
     * @param valeurs     les valeurs permises
     * @return le paramètre
     */
    public static ParametreOutil choix(String nom, String description, boolean obligatoire, List<String> valeurs) {
        return new ParametreOutil(nom, Type.TEXTE, description, obligatoire, valeurs, 0, 0);
    }

    /**
     * Crée un paramètre nombre borné.
     *
     * @param nom         nom du paramètre
     * @param description à quoi il sert
     * @param obligatoire s'il est obligatoire
     * @param min         valeur minimale
     * @param max         valeur maximale
     * @return le paramètre
     */
    public static ParametreOutil nombre(String nom, String description, boolean obligatoire, double min, double max) {
        return new ParametreOutil(nom, Type.NOMBRE, description, obligatoire, List.of(), min, max);
    }
}
