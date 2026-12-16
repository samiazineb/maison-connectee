package ma.projet.maisonconnectee.config;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Charge et donne accès aux réglages de l'application (T0.4).
 *
 * Les valeurs sont lues une seule fois au démarrage depuis le fichier
 * src/main/resources/application.properties. Si une valeur est absente,
 * une valeur par défaut est utilisée (l'application ne plante jamais).
 *
 * C'est une "classe utilitaire" : on ne crée pas d'objet, on appelle
 * directement les méthodes statiques, ex. Configuration.prixKwh().
 */
public final class Configuration {

    private static final Logger log = LoggerFactory.getLogger(Configuration.class);
    private static final Properties PROPS = new Properties();

    // Bloc statique : exécuté une seule fois, au premier usage de la classe.
    static {
        try (InputStream in = Configuration.class.getResourceAsStream("/application.properties")) {
            if (in != null) {
                PROPS.load(in);
                log.info("Configuration chargée depuis application.properties");
            } else {
                log.warn("application.properties introuvable : valeurs par défaut utilisées");
            }
        } catch (Exception e) {
            log.error("Erreur lors du chargement de la configuration", e);
        }
    }

    private Configuration() {
        // Constructeur privé : empêche de créer une instance.
    }

    /** Retourne une valeur texte, ou la valeur par défaut si absente. */
    public static String get(String cle, String valeurParDefaut) {
        return PROPS.getProperty(cle, valeurParDefaut);
    }

    /** Retourne une valeur décimale, ou la valeur par défaut si absente/invalide. */
    public static double getDouble(String cle, double valeurParDefaut) {
        try {
            return Double.parseDouble(PROPS.getProperty(cle));
        } catch (Exception e) {
            return valeurParDefaut;
        }
    }

    /** Retourne une valeur entière, ou la valeur par défaut si absente/invalide. */
    public static int getInt(String cle, int valeurParDefaut) {
        try {
            return Integer.parseInt(PROPS.getProperty(cle));
        } catch (Exception e) {
            return valeurParDefaut;
        }
    }

    // ----- Raccourcis pratiques pour les réglages connus -----

    public static double prixKwh() {
        return getDouble("energie.prix.kwh", 1.20);
    }

    /** Prix du kWh en heures creuses (phase 7). */
    public static double prixKwhCreuses() {
        return getDouble("energie.prix.kwh.creuses", 0.80);
    }

    /** Heure de début des heures creuses, de 0 à 23 (phase 7). */
    public static int debutHeuresCreuses() {
        return getInt("energie.heures.creuses.debut", 22);
    }

    /** Heure de fin des heures creuses, de 0 à 23 (phase 7). */
    public static int finHeuresCreuses() {
        return getInt("energie.heures.creuses.fin", 6);
    }

    public static int vitesseSimulation() {
        return getInt("simulation.vitesse", 60);
    }

    public static String langue() {
        return get("app.langue", "fr");
    }

    // ----- Assistant IA (phase 9) -----

    /** @return le mode de l'assistant au démarrage : automatique, local ou claude */
    public static String modeAssistant() {
        return get("agent.mode", "automatique");
    }

    /** @return le modèle Claude utilisé par l'assistant */
    public static String modeleClaude() {
        return get("agent.claude.modele", "claude-opus-5-5");
    }

    /** @return l'effort de réflexion de Claude : low, medium, high, xhigh ou max */
    public static String effortClaude() {
        return get("agent.claude.effort", "low");
    }

    // ----- Sauvegarde (phase 11) -----

    /**
     * Fichier de sauvegarde. Ordre de priorité : la propriété système {@code maison.sauvegarde}
     * (pratique pour les tests), puis {@code sauvegarde.fichier}, sinon
     * {@code <dossier de l'utilisateur>/.maison-connectee/sauvegarde.json}.
     *
     * @return le chemin du fichier
     */
    public static Path fichierSauvegarde() {
        String chemin = System.getProperty("maison.sauvegarde", get("sauvegarde.fichier", ""));
        if (chemin != null && !chemin.isBlank()) {
            return Path.of(chemin.strip());
        }
        return Path.of(System.getProperty("user.home"), ".maison-connectee", "sauvegarde.json");
    }

    // ----- Base de données -----

    /**
     * Où enregistrer la maison : {@code base} (base de données, par défaut) ou {@code json}
     * (un fichier).
     *
     * @return {@code "base"} ou {@code "json"}
     */
    public static String typeSauvegarde() {
        String type = System.getProperty("maison.sauvegarde.type", get("sauvegarde.type", "base"));
        return "json".equalsIgnoreCase(type.strip()) ? "json" : "base";
    }

    /**
     * Adresse JDBC de la base. Ordre de priorité : la propriété système {@code maison.bd.url},
     * puis {@code bd.url}, sinon une base H2 dans {@code <dossier de l'utilisateur>/.maison-connectee}.
     *
     * @return l'adresse JDBC
     */
    public static String bdUrl() {
        String url = System.getProperty("maison.bd.url", get("bd.url", ""));
        if (url != null && !url.isBlank()) {
            return url.strip();
        }
        Path fichier = Path.of(System.getProperty("user.home"), ".maison-connectee", "maison");
        return "jdbc:h2:" + fichier.toString().replace('\\', '/') + ";MODE=MySQL";
    }

    /** @return l'utilisateur de la base ({@code bd.utilisateur}, « sa » par défaut pour H2) */
    public static String bdUtilisateur() {
        return System.getProperty("maison.bd.utilisateur", get("bd.utilisateur", "sa")).strip();
    }

    /**
     * Mot de passe de la base. Pour ne pas l'écrire dans un fichier partagé sur Git, on peut
     * le donner par la variable d'environnement {@code MAISON_BD_MOTDEPASSE} (prioritaire).
     *
     * @return le mot de passe, vide par défaut
     */
    public static String bdMotDePasse() {
        String variable = System.getenv("MAISON_BD_MOTDEPASSE");
        if (variable != null && !variable.isEmpty()) {
            return variable;
        }
        return System.getProperty("maison.bd.motdepasse", get("bd.motdepasse", ""));
    }

    /** @return l'intervalle de la sauvegarde automatique, en minutes réelles (au moins 1) */
    public static int intervalleSauvegarde() {
        return Math.max(1, getInt("sauvegarde.intervalle.minutes", 2));
    }
}
