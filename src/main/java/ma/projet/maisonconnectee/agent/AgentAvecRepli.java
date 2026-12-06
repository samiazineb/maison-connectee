package ma.projet.maisonconnectee.agent;

import java.util.Objects;

/**
 * Un agent qui essaie d'abord un agent principal (Claude), et passe à un agent de secours (le
 * parseur local) si le premier ne peut pas répondre (T9.2, T9.3).
 *
 * <p>C'est le pattern <b>Décorateur</b> : il implémente {@link Agent} comme ceux qu'il enveloppe,
 * et l'écran de discussion n'a pas besoin de savoir qu'il y a un repli. La réponse de secours
 * porte une remarque qui explique pourquoi Claude n'a pas répondu.
 */
public class AgentAvecRepli implements Agent {

    private final Agent principal;
    private final Agent secours;

    /**
     * Crée l'agent.
     *
     * @param principal l'agent essayé d'abord
     * @param secours   l'agent utilisé si le principal est indisponible
     */
    public AgentAvecRepli(Agent principal, Agent secours) {
        this.principal = Objects.requireNonNull(principal);
        this.secours = Objects.requireNonNull(secours);
    }

    @Override
    public ReponseAgent repondre(String message) {
        try {
            return principal.repondre(message);
        } catch (AgentIndisponibleException e) {
            return secours.repondre(message).avecRemarque(e.getMessage() + " Réponse de l'assistant local.");
        }
    }

    @Override
    public String getNom() {
        return principal.getNom() + " (secours : " + secours.getNom() + ")";
    }

    @Override
    public void oublier() {
        principal.oublier();
        secours.oublier();
    }
}
