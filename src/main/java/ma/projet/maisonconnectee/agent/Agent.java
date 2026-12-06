package ma.projet.maisonconnectee.agent;

/**
 * Un assistant qui comprend une phrase et pilote la maison (phase 9).
 *
 * <p>C'est le pattern <b>Strategy</b> : l'écran de discussion parle à un {@code Agent} sans
 * savoir lequel. Il y en a deux : {@link AgentLocal}, qui comprend des mots-clés hors ligne
 * (T9.2), et {@link AgentClaude}, qui confie la compréhension au modèle Claude (T9.3).
 * {@link AgentAvecRepli} les combine : Claude d'abord, le local si Claude ne répond pas.
 */
public interface Agent {

    /**
     * Répond à un message de l'utilisateur, en agissant sur la maison si besoin.
     *
     * @param message la phrase tapée, par exemple « allume le salon »
     * @return la réponse et les étapes faites
     * @throws AgentIndisponibleException si l'agent ne peut pas répondre du tout (Claude sans clé,
     *                                    sans réseau...)
     */
    ReponseAgent repondre(String message);

    /**
     * Retourne le nom du moteur, affiché sous chaque réponse.
     *
     * @return par exemple « Local » ou « Claude »
     */
    String getNom();

    /** Oublie la conversation en cours (bouton « Nouvelle conversation »). */
    void oublier();
}
