package ma.projet.maisonconnectee.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * L'agent hors ligne : il comprend la phrase avec le {@link InterpreteurLocal} (mots-clés), puis
 * exécute les intentions trouvées avec le {@link CatalogueActions} (T9.2).
 *
 * <p>Il marche toujours, sans réseau ni clé d'API : c'est le <i>fallback</i> de l'assistant.
 */
public class AgentLocal implements Agent {

    /** Nom affiché sous les réponses. */
    public static final String NOM = "Local";

    private final CatalogueActions catalogue;
    private final InterpreteurLocal interpreteur;

    /**
     * Crée l'agent.
     *
     * @param catalogue    les actions possibles
     * @param interpreteur le parseur de phrases
     */
    public AgentLocal(CatalogueActions catalogue, InterpreteurLocal interpreteur) {
        this.catalogue = Objects.requireNonNull(catalogue);
        this.interpreteur = Objects.requireNonNull(interpreteur);
    }

    @Override
    public synchronized ReponseAgent repondre(String message) {
        Comprehension comprise = interpreteur.comprendre(message);
        // switch sur une interface scellée : le compilateur vérifie que tous les cas sont traités.
        return switch (comprise) {
            case Comprehension.Plan plan -> executer(plan);
            case Comprehension.Question q -> new ReponseAgent(q.question(), List.of(), NOM, "");
            case Comprehension.Reponse r -> new ReponseAgent(r.texte(), List.of(), NOM, "");
            case Comprehension.Incompris i -> new ReponseAgent(i.texte(), List.of(), NOM, "");
        };
    }

    private ReponseAgent executer(Comprehension.Plan plan) {
        List<EtapeAgent> etapes = new ArrayList<>();
        for (Intention intention : plan.intentions()) {
            ResultatOutil resultat = catalogue.executer(intention.outil(), intention.arguments());
            etapes.add(new EtapeAgent(intention.outil(), intention.arguments(), resultat));
            if (resultat.succes()) {
                Object piece = intention.arguments().get("piece");
                if (piece != null) {
                    interpreteur.setPieceCourante(String.valueOf(piece));
                }
            }
        }
        return new ReponseAgent(composer(plan, etapes), etapes, NOM, "");
    }

    // Le texte de la réponse : l'annonce, puis le compte rendu de chaque étape, puis les remarques.
    private static String composer(Comprehension.Plan plan, List<EtapeAgent> etapes) {
        List<String> lignes = new ArrayList<>();
        if (!plan.annonce().isBlank()) {
            lignes.add(plan.annonce() + " :");
        }
        for (EtapeAgent etape : etapes) {
            String texte = etape.resultat().message();
            lignes.add(plan.annonce().isBlank() && etapes.size() == 1 ? texte : "• " + texte.replace("\n", "\n  "));
        }
        lignes.addAll(plan.remarques());
        if (!plan.annonce().isBlank() && etapes.stream().allMatch(e -> e.resultat().succes())) {
            lignes.add("C'est prêt.");
        }
        return String.join("\n", lignes);
    }

    @Override
    public String getNom() {
        return NOM;
    }

    @Override
    public synchronized void oublier() {
        interpreteur.oublier();
    }

    /**
     * Retourne le parseur (pour les tests).
     *
     * @return le parseur
     */
    public InterpreteurLocal getInterpreteur() {
        return interpreteur;
    }
}
