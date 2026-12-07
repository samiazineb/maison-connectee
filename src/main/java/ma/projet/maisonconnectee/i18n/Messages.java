package ma.projet.maisonconnectee.i18n;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Les textes de l'interface, dans la langue choisie (T11.2).
 *
 * <p>Les textes ne sont plus écrits dans le code : chacun a une <b>clé</b>
 * ({@code "theme.basculer"}) et sa traduction est rangée dans un fichier par langue :
 * {@code i18n/messages.properties} (français, la langue de référence),
 * {@code messages_en.properties} et {@code messages_ar.properties}. Java les lit avec un
 * {@link ResourceBundle} ; les fichiers FXML y accèdent avec la notation {@code %cle}.
 *
 * <p>Si une traduction manque, le texte français est utilisé, et à défaut la clé elle-même :
 * l'interface n'affiche jamais de trou.
 */
public final class Messages {

    private static final Logger log = LoggerFactory.getLogger(Messages.class);

    /** Nom de base des fichiers de traduction (dans src/main/resources). */
    public static final String FICHIERS = "i18n.messages";

    // Pas de « repli » sur la langue de Windows : le fichier de base est toujours le français.
    private static final ResourceBundle.Control SANS_REPLI =
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
    private static final ResourceBundle FRANCAIS = charger(Langue.FRANCAIS);
    private static final Set<String> CLES_SIGNALEES = ConcurrentHashMap.newKeySet();

    private static volatile Langue langue = Langue.FRANCAIS;
    private static volatile ResourceBundle textes = FRANCAIS;

    private Messages() {
        // Classe utilitaire.
    }

    /**
     * Change la langue des textes. Les écrans déjà affichés doivent être reconstruits.
     *
     * @param nouvelle la langue voulue
     */
    public static void utiliser(Langue nouvelle) {
        Objects.requireNonNull(nouvelle, "La langue est obligatoire");
        textes = nouvelle == Langue.FRANCAIS ? FRANCAIS : charger(nouvelle);
        langue = nouvelle;
        log.info("Langue de l'interface : {}", nouvelle.getCode());
    }

    /** @return la langue actuelle */
    public static Langue langue() {
        return langue;
    }

    /** @return la {@link Locale} de la langue actuelle (dates, nombres) */
    public static Locale locale() {
        return langue.getLocale();
    }

    /** @return les textes de la langue actuelle, pour {@code FXMLLoader} */
    public static ResourceBundle bundle() {
        return textes;
    }

    /**
     * Retourne le texte d'une clé, dans la langue actuelle. Les marques {@code {0}},
     * {@code {1}}… sont remplacées par les valeurs données, dans l'ordre.
     *
     * @param cle     la clé, par exemple {@code "reglages.langue"}
     * @param valeurs les valeurs à insérer dans le texte
     * @return le texte traduit
     */
    public static String t(String cle, Object... valeurs) {
        String texte = brut(cle);
        for (int i = 0; i < valeurs.length; i++) {
            texte = texte.replace("{" + i + "}", String.valueOf(valeurs[i]));
        }
        return texte;
    }

    /**
     * Indique si une clé a une traduction (dans la langue actuelle ou en français).
     *
     * @param cle la clé
     * @return {@code true} si un texte existe
     */
    public static boolean existe(String cle) {
        return textes.containsKey(cle) || FRANCAIS.containsKey(cle);
    }

    private static String brut(String cle) {
        if (textes.containsKey(cle)) {
            return textes.getString(cle);
        }
        if (FRANCAIS.containsKey(cle)) {
            signaler(cle, "traduction manquante en " + langue.getCode());
            return FRANCAIS.getString(cle);
        }
        signaler(cle, "clé inconnue");
        return cle;
    }

    private static void signaler(String cle, String probleme) {
        if (CLES_SIGNALEES.add(langue.getCode() + ":" + cle)) {
            log.warn("Texte « {} » : {}", cle, probleme);
        }
    }

    private static ResourceBundle charger(Langue l) {
        try {
            Locale locale = l == Langue.FRANCAIS ? Locale.ROOT : l.getLocale();
            return ResourceBundle.getBundle(FICHIERS, locale, Messages.class.getClassLoader(), SANS_REPLI);
        } catch (MissingResourceException e) {
            throw new IllegalStateException("Fichier de traduction introuvable pour " + l.getCode(), e);
        }
    }
}
