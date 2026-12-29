package ma.projet.maisonconnectee.securite;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hache les mots de passe avec <b>PBKDF2</b> (HMAC-SHA256) et un <b>sel</b> aléatoire.
 *
 * <ul>
 *   <li>Le <b>sel</b> (16 octets aléatoires, différents pour chaque compte) empêche de
 *       reconnaître deux comptes qui ont le même mot de passe, et rend inutiles les tables
 *       d'empreintes précalculées.</li>
 *   <li>Les <b>itérations</b> (des dizaines de milliers) rendent chaque essai lent : deviner un
 *       mot de passe par force brute devient très coûteux.</li>
 * </ul>
 *
 * <p>Le résultat est une seule chaîne {@code PBKDF2$itérations$sel$empreinte}, enregistrée
 * dans la colonne {@code utilisateur.mot_de_passe}. Le mot de passe lui-même n'est jamais
 * enregistré.
 */
public final class HacheurMotDePasse {

    private static final String ALGORITHME = "PBKDF2WithHmacSHA256";
    private static final String PREFIXE = "PBKDF2";
    private static final int ITERATIONS = 120_000;
    private static final int OCTETS_SEL = 16;
    private static final int BITS_EMPREINTE = 256;
    private static final SecureRandom HASARD = new SecureRandom();

    private HacheurMotDePasse() {
        // Classe utilitaire.
    }

    /**
     * Hache un mot de passe avec un nouveau sel.
     *
     * @param motDePasse le mot de passe en clair
     * @return la chaîne à enregistrer, par exemple {@code PBKDF2$120000$q2V...$8fK...}
     */
    public static String hacher(String motDePasse) {
        Objects.requireNonNull(motDePasse, "Le mot de passe est obligatoire");
        byte[] sel = new byte[OCTETS_SEL];
        HASARD.nextBytes(sel);
        byte[] empreinte = pbkdf2(motDePasse, sel, ITERATIONS);
        Base64.Encoder base64 = Base64.getEncoder();
        return PREFIXE + "$" + ITERATIONS + "$" + base64.encodeToString(sel) + "$" + base64.encodeToString(empreinte);
    }

    /**
     * Vérifie un mot de passe saisi contre une empreinte enregistrée.
     *
     * @param motDePasse le mot de passe saisi
     * @param enregistre la chaîne enregistrée par {@link #hacher(String)}
     * @return {@code true} si le mot de passe est le bon
     */
    public static boolean verifier(String motDePasse, String enregistre) {
        if (motDePasse == null || enregistre == null) {
            return false;
        }
        String[] parties = enregistre.split("\\$");
        if (parties.length != 4 || !PREFIXE.equals(parties[0])) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parties[1]);
            byte[] sel = Base64.getDecoder().decode(parties[2]);
            byte[] attendue = Base64.getDecoder().decode(parties[3]);
            // Comparaison en temps constant : la durée ne révèle pas combien d'octets sont justes.
            return MessageDigest.isEqual(attendue, pbkdf2(motDePasse, sel, iterations));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(String motDePasse, byte[] sel, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), sel, iterations, BITS_EMPREINTE);
        try {
            return SecretKeyFactory.getInstance(ALGORITHME).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponible dans ce Java", e);
        } finally {
            spec.clearPassword();
        }
    }
}
