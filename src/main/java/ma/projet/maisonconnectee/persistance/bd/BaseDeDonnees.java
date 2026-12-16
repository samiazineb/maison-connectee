package ma.projet.maisonconnectee.persistance.bd;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ma.projet.maisonconnectee.config.Configuration;
import ma.projet.maisonconnectee.persistance.PersistanceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Accès à la base de données par JDBC : MySQL, ou H2 (base intégrée à l'application).
 *
 * <p>Le reste de l'application ne sait pas quelle base est utilisée : seule l'adresse JDBC
 * change ({@code jdbc:mysql://...} ou {@code jdbc:h2:...}), lue dans
 * {@code application.properties}. Le même SQL fonctionne sur les deux, car H2 est lancée en
 * mode de compatibilité MySQL.
 *
 * <p>{@link #initialiser()} exécute le script {@code /sql/schema.sql}, qui crée les tables
 * manquantes sans toucher aux données existantes.
 */
public final class BaseDeDonnees {

    private static final Logger log = LoggerFactory.getLogger(BaseDeDonnees.class);
    private static final String SCHEMA = "/sql/schema.sql";

    private final String url;
    private final String utilisateur;
    private final String motDePasse;
    private volatile boolean initialisee;

    /**
     * Crée l'accès à une base.
     *
     * @param url         l'adresse JDBC, par exemple {@code jdbc:mysql://localhost:3306/maison_connectee}
     * @param utilisateur le nom d'utilisateur de la base
     * @param motDePasse  son mot de passe (peut être vide)
     */
    public BaseDeDonnees(String url, String utilisateur, String motDePasse) {
        this.url = Objects.requireNonNull(url, "L'adresse de la base est obligatoire").strip();
        this.utilisateur = utilisateur == null ? "" : utilisateur;
        this.motDePasse = motDePasse == null ? "" : motDePasse;
    }

    /**
     * Crée l'accès à la base décrite dans {@code application.properties}.
     *
     * @return la base configurée
     */
    public static BaseDeDonnees depuisConfiguration() {
        return new BaseDeDonnees(Configuration.bdUrl(), Configuration.bdUtilisateur(), Configuration.bdMotDePasse());
    }

    /**
     * Crée une base H2 en mémoire, vide, qui disparaît à la fin du programme (pour les tests).
     *
     * @param nom un nom propre à cette base
     * @return la base
     */
    public static BaseDeDonnees enMemoire(String nom) {
        return new BaseDeDonnees("jdbc:h2:mem:" + nom + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
    }

    /**
     * Ouvre une connexion. À fermer après usage (try-with-resources).
     *
     * @return une nouvelle connexion
     * @throws SQLException si la base est injoignable ou les identifiants faux
     */
    public Connection ouvrir() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    /**
     * Crée les tables manquantes. Ne fait rien les fois suivantes.
     *
     * @throws PersistanceException si la base est injoignable ou le script invalide
     */
    public synchronized void initialiser() {
        if (initialisee) {
            return;
        }
        try (Connection connexion = ouvrir(); Statement instruction = connexion.createStatement()) {
            for (String sql : instructions(lireScript(SCHEMA))) {
                instruction.execute(sql);
            }
            initialisee = true;
            log.info("Base de données prête : {}", description());
        } catch (SQLException e) {
            throw new PersistanceException("Base de données injoignable (" + description() + ") : "
                    + e.getMessage(), e);
        }
    }

    /**
     * Exécute un script SQL (par exemple {@code sql/donnees-demo.sql}) dans une seule
     * transaction, après avoir créé les tables si besoin.
     *
     * @param script le texte du script : des instructions terminées par « ; » en fin de ligne
     * @throws SQLException si une instruction échoue (rien n'est alors gardé)
     */
    public void executerScript(String script) throws SQLException {
        initialiser();
        try (Connection connexion = ouvrir(); Statement requete = connexion.createStatement()) {
            connexion.setAutoCommit(false);
            try {
                for (String sql : instructions(script)) {
                    requete.execute(sql);
                }
                connexion.commit();
            } catch (SQLException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    /**
     * Décrit la base pour l'afficher : son type et son adresse, sans les options ni le mot
     * de passe.
     *
     * @return par exemple « MySQL — jdbc:mysql://localhost:3306/maison_connectee »
     */
    public String description() {
        int options = url.indexOf(url.startsWith("jdbc:h2") ? ';' : '?');
        return (estMySql() ? "MySQL" : estH2() ? "H2" : "JDBC") + " — " + (options < 0 ? url : url.substring(0, options));
    }

    /**
     * Indique si la base est un serveur MySQL.
     *
     * @return vrai pour une adresse {@code jdbc:mysql:}
     */
    public boolean estMySql() {
        return url.startsWith("jdbc:mysql:");
    }

    /**
     * Indique si la base est H2 (intégrée).
     *
     * @return vrai pour une adresse {@code jdbc:h2:}
     */
    public boolean estH2() {
        return url.startsWith("jdbc:h2:");
    }

    /**
     * Lit un script SQL rangé dans les ressources de l'application.
     *
     * @param chemin par exemple {@code /sql/schema.sql}
     * @return le texte du script
     */
    static String lireScript(String chemin) {
        try (InputStream flux = BaseDeDonnees.class.getResourceAsStream(chemin)) {
            if (flux == null) {
                throw new PersistanceException("Script SQL introuvable : " + chemin);
            }
            return new String(flux.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistanceException("Script SQL illisible : " + chemin, e);
        }
    }

    /**
     * Découpe un script en instructions : retire les commentaires {@code --} et coupe à
     * chaque point-virgule de fin de ligne.
     *
     * @param script le texte du script
     * @return les instructions, sans le point-virgule final
     */
    static List<String> instructions(String script) {
        List<String> resultat = new ArrayList<>();
        StringBuilder courante = new StringBuilder();
        for (String ligne : script.split("\\R")) {
            String sansCommentaire = ligne.strip().startsWith("--") ? "" : ligne;
            courante.append(sansCommentaire).append('\n');
            if (sansCommentaire.strip().endsWith(";")) {
                String sql = courante.toString().strip();
                resultat.add(sql.substring(0, sql.length() - 1).strip());
                courante.setLength(0);
            }
        }
        if (!courante.toString().isBlank()) {
            resultat.add(courante.toString().strip());
        }
        return resultat;
    }
}
