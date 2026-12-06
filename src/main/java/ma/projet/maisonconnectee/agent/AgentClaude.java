package ma.projet.maisonconnectee.agent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.CredentialResolutionException;
import com.anthropic.errors.InternalServerException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.errors.OverloadedException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.ServiceUnavailableException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaContentBlockParam;
import com.anthropic.models.beta.messages.BetaFallbacksParam;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaMessageParam;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.BetaTextBlock;
import com.anthropic.models.beta.messages.BetaTool;
import com.anthropic.models.beta.messages.BetaToolResultBlockParam;
import com.anthropic.models.beta.messages.BetaToolUseBlock;
import com.anthropic.models.beta.messages.MessageCreateParams;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;

/**
 * L'agent qui confie la compréhension des phrases au modèle Claude d'Anthropic, avec ses
 * « outils » (<i>function calling</i>, T9.3).
 *
 * <p>Chaque outil du {@link CatalogueActions} est décrit à Claude (nom, description, schéma JSON
 * de ses paramètres). Claude lit la phrase et répond soit par du texte, soit par des demandes
 * d'appel d'outils ; l'application exécute alors ces outils elle-même et renvoie les résultats à
 * Claude, qui peut enchaîner d'autres appels (T9.5) avant de répondre. C'est une <b>boucle</b> :
 * requête → appels d'outils → résultats → requête... jusqu'à la réponse finale.
 *
 * <p>Claude ne touche jamais la maison directement : il ne peut que <i>demander</i> les outils du
 * catalogue, qui vérifient leurs arguments. La conversation est gardée en mémoire, ce qui permet
 * « allume le bureau », puis « baisse-la un peu ».
 */
public class AgentClaude implements Agent {

    /** Nom affiché sous les réponses. */
    public static final String NOM = "Claude";

    private static final Logger log = LoggerFactory.getLogger(AgentClaude.class);

    // Nombre maximal d'allers-retours avec Claude pour un seul message (garde-fou).
    private static final int TOURS_MAX = 10;
    // Au-delà, on repart d'une conversation neuve (la mémoire reste bornée).
    private static final int MESSAGES_MAX = 60;

    private final CatalogueActions catalogue;
    private final Supplier<AnthropicClient> fabriqueClient;
    private final String modele;
    private final BetaOutputConfig.Effort effort;
    private final String consignes;
    private final List<BetaTool> outils;
    private final List<BetaMessageParam> historique = new ArrayList<>();
    private AnthropicClient client;

    /**
     * Crée l'agent avec le client par défaut : la clé est lue dans la variable d'environnement
     * {@code ANTHROPIC_API_KEY} (ou le profil {@code ant auth login}).
     *
     * @param catalogue les actions que Claude peut demander
     * @param maison    la maison, décrite à Claude
     * @param modele    l'identifiant du modèle, par exemple {@code "claude-opus-5-5"}
     * @param effort    l'effort de réflexion : {@code low}, {@code medium}, {@code high}...
     */
    public AgentClaude(CatalogueActions catalogue, Maison maison, String modele, String effort) {
        this(catalogue, maison, AgentClaude::clientParDefaut, modele, effort);
    }

    /**
     * Crée l'agent avec un client donné (utile pour les tests, avec un faux serveur).
     *
     * @param catalogue      les actions que Claude peut demander
     * @param maison         la maison, décrite à Claude
     * @param fabriqueClient crée le client au premier message
     * @param modele         l'identifiant du modèle
     * @param effort         l'effort de réflexion
     */
    public AgentClaude(CatalogueActions catalogue, Maison maison, Supplier<AnthropicClient> fabriqueClient,
                       String modele, String effort) {
        this.catalogue = Objects.requireNonNull(catalogue);
        this.fabriqueClient = Objects.requireNonNull(fabriqueClient);
        this.modele = Objects.requireNonNull(modele);
        this.effort = BetaOutputConfig.Effort.of(effort.strip().toLowerCase(Locale.ROOT));
        this.consignes = consignes(maison);
        this.outils = catalogue.getOutils().stream().map(AgentClaude::decrire).toList();
    }

    private static AnthropicClient clientParDefaut() {
        return AnthropicOkHttpClient.builder().fromEnv().timeout(Duration.ofSeconds(90)).build();
    }

    @Override
    public synchronized ReponseAgent repondre(String message) {
        AnthropicClient c = client();
        if (historique.size() > MESSAGES_MAX) {
            historique.clear();
        }
        // On travaille sur une copie : si Claude échoue en route, l'historique reste valide.
        List<BetaMessageParam> conversation = new ArrayList<>(historique);
        conversation.add(BetaMessageParam.ofUser(message));
        List<EtapeAgent> etapes = new ArrayList<>();

        for (int tour = 0; tour < TOURS_MAX; tour++) {
            BetaMessage reponse;
            try {
                reponse = c.beta().messages().create(parametres(conversation));
            } catch (AnthropicException e) {
                AgentIndisponibleException erreur = traduire(e);
                if (etapes.isEmpty()) {
                    throw erreur; // rien n'a été fait : l'agent local peut prendre le relais
                }
                // Des actions ont déjà été faites : on ne les refait pas avec l'agent local.
                return new ReponseAgent("Je me suis interrompu en route. " + erreur.getMessage(), etapes, NOM, "");
            }
            conversation.add(reponse.toParam());

            BetaStopReason arret = reponse.stopReason().orElse(BetaStopReason.END_TURN);
            if (arret.equals(BetaStopReason.REFUSAL)) {
                return new ReponseAgent("Je ne peux pas donner suite à cette demande.", etapes, NOM, "");
            }
            List<BetaToolUseBlock> appels = reponse.content().stream()
                    .flatMap(bloc -> bloc.toolUse().stream()).toList();
            if (!arret.equals(BetaStopReason.TOOL_USE) || appels.isEmpty()) {
                memoriser(conversation);
                String texte = texte(reponse);
                return new ReponseAgent(texte.isBlank() ? "C'est fait." : texte, etapes, NOM, "");
            }
            // Claude demande des outils : on les exécute tous, puis on renvoie tous les résultats
            // dans un seul message.
            List<BetaContentBlockParam> resultats = new ArrayList<>();
            for (BetaToolUseBlock appel : appels) {
                Map<String, Object> arguments = arguments(appel);
                ResultatOutil resultat = catalogue.executer(appel.name(), arguments);
                etapes.add(new EtapeAgent(appel.name(), arguments, resultat));
                resultats.add(BetaContentBlockParam.ofToolResult(BetaToolResultBlockParam.builder()
                        .toolUseId(appel.id())
                        .content(resultat.message())
                        .isError(!resultat.succes())
                        .build()));
            }
            conversation.add(BetaMessageParam.ofUserOfContentBlockParams(resultats));
        }
        conversation.add(BetaMessageParam.ofAssistant("J'ai atteint la limite d'étapes pour ce message."));
        memoriser(conversation);
        return new ReponseAgent("J'ai fait beaucoup d'étapes et je me suis arrêté là. Dites-moi s'il faut continuer.",
                etapes, NOM, "");
    }

    @Override
    public String getNom() {
        return NOM;
    }

    @Override
    public synchronized void oublier() {
        historique.clear();
    }

    /**
     * Retourne la description des outils envoyée à Claude (pour les tests).
     *
     * @return un outil par entrée du catalogue
     */
    public List<BetaTool> getOutils() {
        return outils;
    }

    /**
     * Retourne les consignes données à Claude (prompt système).
     *
     * @return le texte des consignes
     */
    public String getConsignes() {
        return consignes;
    }

    // ----- Requête -----

    private AnthropicClient client() {
        if (client == null) {
            try {
                client = fabriqueClient.get();
            } catch (AnthropicException | IllegalStateException e) {
                throw traduire(e);
            }
        }
        return client;
    }

    private MessageCreateParams parametres(List<BetaMessageParam> conversation) {
        MessageCreateParams.Builder requete = MessageCreateParams.builder()
                .model(modele)
                .maxTokens(16000L)
                .system(consignes)
                .outputConfig(BetaOutputConfig.builder().effort(effort).build())
                // Si Claude refuse par prudence, l'API essaie d'elle-même un autre modèle.
                .fallbacks(BetaFallbacksParam.ofDefault())
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                .messages(conversation);
        outils.forEach(requete::addTool);
        return requete.build();
    }

    private void memoriser(List<BetaMessageParam> conversation) {
        historique.clear();
        historique.addAll(conversation);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> arguments(BetaToolUseBlock appel) {
        try {
            Map<String, Object> valeurs = appel._input().convert(Map.class);
            return valeurs == null ? Map.of() : new LinkedHashMap<>(valeurs);
        } catch (RuntimeException e) {
            log.warn("Arguments illisibles pour {} : {}", appel.name(), e.getMessage());
            return Map.of();
        }
    }

    private static String texte(BetaMessage reponse) {
        return reponse.content().stream()
                .flatMap(bloc -> bloc.text().stream())
                .map(BetaTextBlock::text)
                .collect(Collectors.joining("\n"))
                .strip();
    }

    // Une erreur du SDK devient un message lisible (du cas le plus précis au plus général).
    private static AgentIndisponibleException traduire(RuntimeException e) {
        String message;
        if (e instanceof NoCredentialsException || e instanceof CredentialResolutionException
                || e instanceof IllegalStateException) {
            message = "Aucune clé d'API Claude n'est configurée (variable d'environnement ANTHROPIC_API_KEY).";
        } else if (e instanceof UnauthorizedException) {
            message = "La clé d'API Claude a été refusée.";
        } else if (e instanceof PermissionDeniedException) {
            message = "Cette clé d'API n'a pas accès au modèle demandé.";
        } else if (e instanceof RateLimitException) {
            message = "Claude reçoit trop de demandes, réessayez dans un instant.";
        } else if (e instanceof OverloadedException || e instanceof ServiceUnavailableException
                || e instanceof InternalServerException) {
            message = "Claude est momentanément indisponible.";
        } else if (e instanceof AnthropicServiceException service) {
            message = "Claude a renvoyé une erreur (" + service.statusCode() + ").";
        } else if (e instanceof AnthropicIoException) {
            message = "Impossible de joindre Claude : vérifiez la connexion internet.";
        } else {
            message = "Claude n'a pas pu répondre : " + e.getMessage();
        }
        log.warn("Agent Claude indisponible : {} ({})", message, e.toString());
        return new AgentIndisponibleException(message, e);
    }

    // ----- Description des outils et de la maison -----

    // Un outil du catalogue devient un outil Claude : nom, description et schéma JSON.
    private static BetaTool decrire(OutilAgent outil) {
        BetaTool.InputSchema.Properties.Builder proprietes = BetaTool.InputSchema.Properties.builder();
        List<String> obligatoires = new ArrayList<>();
        for (ParametreOutil p : outil.getParametres()) {
            Map<String, Object> schema = new LinkedHashMap<>();
            schema.put("type", p.type() == ParametreOutil.Type.NOMBRE ? "number" : "string");
            schema.put("description", p.description());
            if (!p.valeurs().isEmpty()) {
                schema.put("enum", p.valeurs());
            }
            if (p.type() == ParametreOutil.Type.NOMBRE) {
                schema.put("minimum", p.min());
                schema.put("maximum", p.max());
            }
            proprietes.putAdditionalProperty(p.nom(), JsonValue.from(schema));
            if (p.obligatoire()) {
                obligatoires.add(p.nom());
            }
        }
        return BetaTool.builder()
                .name(outil.getId())
                .description(outil.getDescription())
                .inputSchema(BetaTool.InputSchema.builder()
                        .properties(proprietes.build())
                        .required(obligatoires)
                        .putAdditionalProperty("additionalProperties", JsonValue.from(false))
                        .build())
                .build();
    }

    // Le prompt système : le rôle de l'assistant, la maison, et quelques règles de conduite.
    private static String consignes(Maison maison) {
        StringBuilder pieces = new StringBuilder();
        for (Piece piece : maison.getPieces()) {
            pieces.append("- ").append(piece.getNom()).append(" : ")
                    .append(piece.getAppareils().stream()
                            .map(a -> a.getNom() + " (" + a.getType().getLibelle().toLowerCase(Locale.ROOT) + ")")
                            .collect(Collectors.joining(", ")))
                    .append('\n');
        }
        long sansPiece = maison.getAppareils().stream().map(Appareil::getPiece).filter(p -> p.isEmpty()).count();
        return """
                Tu es l'assistant d'une maison connectée simulée, « %s ». L'utilisateur te parle en \
                langage naturel ; tu pilotes la maison uniquement avec les outils fournis.

                Pièces et appareils :
                %s%s
                Règles :
                - Réponds en français, en une à trois phrases courtes, sans tableau ni titre.
                - Pour agir, appelle un outil. Ne dis jamais qu'une action est faite si l'outil ne l'a pas \
                confirmé ; si un outil échoue, explique pourquoi en une phrase.
                - Comprends les demandes indirectes : « il fait sombre » → allumer les lumières de la pièce ; \
                « j'ai froid » → monter la température ; « trop de soleil » → fermer les volets ; \
                « il fait chaud » → climatisation ou ventilateur de la pièce.
                - « ici » désigne la dernière pièce dont on a parlé. Si la pièce reste inconnue et que \
                plusieurs pièces sont possibles, demande laquelle avant d'agir.
                - Pour un objectif en plusieurs étapes (« prépare la maison pour la nuit », « je pars », \
                « je rentre »), regarde d'abord etat_maison, puis enchaîne les outils utiles (lumières, \
                volets, porte, alarme, température...) et résume ce que tu as fait. N'éteins jamais le \
                réfrigérateur.
                - Pour une question (température, consommation, état, conseils), utilise l'outil \
                correspondant et donne la réponse chiffrée.
                """.formatted(maison.getNom(), pieces, sansPiece > 0 ? "- (et " + sansPiece + " appareil(s) sans pièce)\n" : "");
    }
}
