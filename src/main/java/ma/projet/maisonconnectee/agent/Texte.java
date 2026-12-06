package ma.projet.maisonconnectee.agent;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Petits outils pour comparer du texte tapé par l'utilisateur (T9.2).
 *
 * <p>Pour comprendre « Allume la lumière de l'entrée ! », on compare des textes <b>normalisés</b> :
 * en minuscules, sans accents, sans ponctuation. « Entrée », « entree » et « ENTRÉE » deviennent
 * alors le même mot.
 */
public final class Texte {

    // Petits mots qui ne servent pas à reconnaître une pièce ou un appareil.
    private static final Set<String> MOTS_VIDES = Set.of(
            "le", "la", "les", "l", "un", "une", "des", "de", "du", "d", "a", "au", "aux", "en", "et",
            "dans", "sur", "pour", "par", "avec", "mon", "ma", "mes", "ton", "ta", "tes", "son", "sa",
            "ses", "ce", "cet", "cette", "ces", "moi", "toi", "nous", "vous", "il", "elle", "on", "je",
            "j", "tu", "s", "stp", "svp", "plait", "te", "y", "qu", "que", "est", "fait");

    private Texte() {
        // Classe utilitaire.
    }

    /**
     * Normalise un texte : minuscules, sans accents, ponctuation et apostrophes remplacées par des
     * espaces, espaces multiples réduits.
     *
     * @param texte le texte à normaliser (peut être {@code null})
     * @return par exemple {@code "allume la lumiere de l entree"} ; jamais {@code null}
     */
    public static String normaliser(String texte) {
        if (texte == null) {
            return "";
        }
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase(Locale.ROOT)
                .replace('°', ' ')
                .replaceAll("(?<=[a-z])-(?=[a-z])", " ") // « peux-tu » → « peux tu », mais garde « -2 »
                .replaceAll("[^a-z0-9%,.+-]+", " ")
                .replaceAll("(?<![0-9])[,.]|[,.](?![0-9])", " ") // garde 21.5 et 21,5
                .replaceAll("\\s+", " ")
                .strip();
    }

    /**
     * Découpe un texte normalisé en mots.
     *
     * @param texteNormalise un texte déjà passé par {@link #normaliser(String)}
     * @return la liste des mots
     */
    public static List<String> mots(String texteNormalise) {
        return texteNormalise.isBlank() ? List.of() : Arrays.asList(texteNormalise.split(" "));
    }

    /**
     * Les mots « utiles » d'un nom (sans les petits mots comme « de », « la »).
     *
     * @param texte un nom quelconque, par exemple {@code "Lampe de l'entrée"}
     * @return par exemple {@code [lampe, entree]}
     */
    public static List<String> motsUtiles(String texte) {
        return mots(normaliser(texte)).stream().filter(m -> !MOTS_VIDES.contains(m)).toList();
    }

    /**
     * Deux mots désignent-ils la même chose ? Égaux, au pluriel près (« lampe » / « lampes »), ou
     * de même racine (« parents » / « parentale »).
     *
     * @param a un mot normalisé
     * @param b un autre mot normalisé
     * @return {@code true} s'ils se correspondent
     */
    public static boolean motsProches(String a, String b) {
        if (a.equals(b)) {
            return true;
        }
        String ra = sansPluriel(a);
        String rb = sansPluriel(b);
        if (ra.equals(rb)) {
            return true;
        }
        int commun = 0;
        while (commun < ra.length() && commun < rb.length() && ra.charAt(commun) == rb.charAt(commun)) {
            commun++;
        }
        return commun >= 6;
    }

    /**
     * Indique si la phrase contient un mot proche de celui donné.
     *
     * @param mots les mots de la phrase
     * @param mot  le mot cherché
     * @return {@code true} si un mot de la phrase lui correspond
     */
    public static boolean contientMot(List<String> mots, String mot) {
        return mots.stream().anyMatch(m -> motsProches(m, mot));
    }

    /**
     * Indique si un texte normalisé contient une expression de plusieurs mots, mot pour mot.
     *
     * @param texteNormalise le texte normalisé
     * @param expression     l'expression, normalisée elle aussi (par exemple {@code "il fait froid"})
     * @return {@code true} si l'expression y apparaît entre deux limites de mots
     */
    public static boolean contientExpression(String texteNormalise, String expression) {
        return (" " + texteNormalise + " ").contains(" " + expression + " ");
    }

    private static String sansPluriel(String mot) {
        if (mot.length() > 3 && (mot.endsWith("s") || mot.endsWith("x"))) {
            return mot.substring(0, mot.length() - 1);
        }
        return mot;
    }
}
