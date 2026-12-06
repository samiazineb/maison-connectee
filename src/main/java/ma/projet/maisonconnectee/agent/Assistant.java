package ma.projet.maisonconnectee.agent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.anthropic.client.AnthropicClient;

/**
 * Point d'entrée de l'assistant pour l'interface (phase 9) : il choisit l'agent qui répond selon
 * le {@link Mode} demandé.
 *
 * <p>C'est une <b>façade</b> : l'écran de discussion ne connaît que {@link #repondre(String)} et
 * {@link #setMode(Mode)}, pas le catalogue, le parseur ni le client Claude.
 */
public class Assistant {

    /** Les façons de comprendre les phrases. */
    public enum Mode {
        /** Claude s'il est configuré, sinon (ou s'il ne répond pas) l'agent local. */
        AUTOMATIQUE("Automatique"),
        /** Toujours l'agent local, hors ligne. */
        LOCAL("Local (hors ligne)"),
        /** Toujours Claude ; une erreur s'il n'est pas disponible. */
        CLAUDE("Claude");

        private final String libelle;

        Mode(String libelle) {
            this.libelle = libelle;
        }

        /**
         * Retrouve un mode à partir de la configuration.
         *
         * @param texte par exemple {@code "local"}
         * @return le mode, {@link #AUTOMATIQUE} si le texte est inconnu
         */
        public static Mode depuis(String texte) {
            return Arrays.stream(values()).filter(m -> m.name().equalsIgnoreCase(texte.strip()))
                    .findFirst().orElse(AUTOMATIQUE);
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    private final CatalogueActions catalogue;
    private final AgentLocal local;
    private final AgentClaude claude;
    private final Supplier<Boolean> claudeConfigure;
    private volatile Mode mode;

    /**
     * Crée l'assistant de l'application.
     *
     * @param env    ce que l'assistant peut consulter ou commander
     * @param modele le modèle Claude, par exemple {@code "claude-opus-5-5"}
     * @param effort l'effort de réflexion de Claude ({@code low}, {@code medium}...)
     * @param mode   le mode de départ
     */
    public Assistant(EnvironnementAgent env, String modele, String effort, Mode mode) {
        this(CatalogueActions.standard(env), env, null, Assistant::cleDetectee, modele, effort, mode);
    }

    /**
     * Crée l'assistant avec un client Claude donné (pour les tests, avec un faux serveur).
     *
     * @param env             ce que l'assistant peut consulter ou commander
     * @param client          crée le client Claude
     * @param claudeConfigure dit si Claude est utilisable (clé présente)
     * @param mode            le mode de départ
     */
    public Assistant(EnvironnementAgent env, Supplier<AnthropicClient> client, Supplier<Boolean> claudeConfigure, Mode mode) {
        this(CatalogueActions.standard(env), env, client, claudeConfigure, "claude-opus-5-5", "low", mode);
    }

    private Assistant(CatalogueActions catalogue, EnvironnementAgent env, Supplier<AnthropicClient> client,
                      Supplier<Boolean> claudeConfigure, String modele, String effort, Mode mode) {
        this.catalogue = catalogue;
        this.local = new AgentLocal(catalogue, new InterpreteurLocal(catalogue.getResolveur(), env.scenarios(), env.horloge()));
        this.claude = client == null
                ? new AgentClaude(catalogue, env.maison(), modele, effort)
                : new AgentClaude(catalogue, env.maison(), client, modele, effort);
        this.claudeConfigure = Objects.requireNonNull(claudeConfigure);
        this.mode = Objects.requireNonNull(mode);
    }

    /**
     * Répond à un message avec l'agent du mode choisi.
     *
     * @param message la phrase de l'utilisateur
     * @return la réponse ; jamais d'exception, même si Claude est injoignable
     */
    public ReponseAgent repondre(String message) {
        return switch (mode) {
            case LOCAL -> local.repondre(message);
            case CLAUDE -> {
                try {
                    yield claude.repondre(message);
                } catch (AgentIndisponibleException e) {
                    yield new ReponseAgent(e.getMessage() + " Choisissez le mode « Local » ou « Automatique ».",
                            List.of(), AgentClaude.NOM, "");
                }
            }
            case AUTOMATIQUE -> claudeConfigure.get()
                    ? new AgentAvecRepli(claude, local).repondre(message)
                    : local.repondre(message);
        };
    }

    /**
     * Oublie la conversation (les deux agents).
     */
    public void oublier() {
        local.oublier();
        claude.oublier();
    }

    /**
     * Retourne le mode actuel.
     *
     * @return le mode
     */
    public Mode getMode() {
        return mode;
    }

    /**
     * Change de mode.
     *
     * @param mode le nouveau mode
     */
    public void setMode(Mode mode) {
        this.mode = Objects.requireNonNull(mode);
    }

    /**
     * Indique si Claude peut être utilisé (une clé ou une connexion Anthropic est présente).
     *
     * @return {@code true} si Claude est configuré
     */
    public boolean claudeConfigure() {
        return claudeConfigure.get();
    }

    /**
     * Retourne le catalogue d'actions.
     *
     * @return le catalogue
     */
    public CatalogueActions getCatalogue() {
        return catalogue;
    }

    /**
     * Retourne l'agent local.
     *
     * @return l'agent local
     */
    public AgentLocal getAgentLocal() {
        return local;
    }

    /**
     * Retourne l'agent Claude.
     *
     * @return l'agent Claude
     */
    public AgentClaude getAgentClaude() {
        return claude;
    }

    /**
     * Cherche des identifiants Anthropic : une clé d'API dans l'environnement, ou un profil
     * créé par {@code ant auth login}.
     *
     * @return {@code true} si une clé ou un profil est présent
     */
    public static boolean cleDetectee() {
        for (String variable : List.of("ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "ANTHROPIC_PROFILE")) {
            String valeur = System.getenv(variable);
            if (valeur != null && !valeur.isBlank()) {
                return true;
            }
        }
        String xdg = System.getenv("XDG_CONFIG_HOME");
        Path dossier = xdg != null && !xdg.isBlank() ? Path.of(xdg, "anthropic")
                : Path.of(System.getProperty("user.home"), ".config", "anthropic");
        try (var fichiers = Files.list(dossier)) {
            return fichiers.findAny().isPresent();
        } catch (Exception e) {
            return false;
        }
    }
}
