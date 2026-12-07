package ma.projet.maisonconnectee.i18n;

import java.util.Locale;

/**
 * Les langues de l'interface (T11.2).
 *
 * <p>Chaque langue connaît son code, son nom écrit dans la langue elle-même (pour que chacun
 * la reconnaisse dans la liste) et son sens d'écriture : l'arabe s'écrit de droite à gauche,
 * l'interface est alors retournée comme un miroir.
 */
public enum Langue {

    /** Français : la langue d'origine de l'application. */
    FRANCAIS("fr", "Français", false),
    /** Anglais. */
    ANGLAIS("en", "English", false),
    /** Arabe, écrit de droite à gauche. */
    ARABE("ar", "العربية", true);

    private final String code;
    private final String nomNatif;
    private final boolean droiteAGauche;

    Langue(String code, String nomNatif, boolean droiteAGauche) {
        this.code = code;
        this.nomNatif = nomNatif;
        this.droiteAGauche = droiteAGauche;
    }

    /**
     * Retrouve une langue d'après son code.
     *
     * @param code {@code fr}, {@code en} ou {@code ar} (majuscules acceptées)
     * @return la langue, ou le français si le code est inconnu ou absent
     */
    public static Langue depuis(String code) {
        if (code != null) {
            for (Langue langue : values()) {
                if (langue.code.equalsIgnoreCase(code.strip())) {
                    return langue;
                }
            }
        }
        return FRANCAIS;
    }

    /** @return le code ISO de la langue, par exemple {@code "en"} */
    public String getCode() {
        return code;
    }

    /** @return le nom de la langue écrit dans cette langue, par exemple {@code "English"} */
    public String getNomNatif() {
        return nomNatif;
    }

    /** @return {@code true} si la langue s'écrit de droite à gauche (arabe) */
    public boolean estDeDroiteAGauche() {
        return droiteAGauche;
    }

    /** @return la {@link Locale} Java correspondante (formats des dates et des nombres) */
    public Locale getLocale() {
        return Locale.forLanguageTag(code);
    }

    @Override
    public String toString() {
        return nomNatif;
    }
}
