package ma.projet.maisonconnectee.agent.outil;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.ArgumentInvalideException;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResolveurCibles;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.agent.Texte;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capteur.Capteur;

/**
 * Lit les capteurs : température, humidité, luminosité, mouvement, ouvertures, fumée (T9.1).
 */
public class OutilCapteurs implements OutilAgent {

    // Grandeur demandée → type de capteur.
    private static final Map<String, TypeAppareil> GRANDEURS = Map.of(
            "temperature", TypeAppareil.CAPTEUR_TEMPERATURE,
            "humidite", TypeAppareil.CAPTEUR_HUMIDITE,
            "luminosite", TypeAppareil.CAPTEUR_LUMINOSITE,
            "mouvement", TypeAppareil.CAPTEUR_MOUVEMENT,
            "ouverture", TypeAppareil.CAPTEUR_OUVERTURE,
            "fumee", TypeAppareil.DETECTEUR_FUMEE);

    private final ResolveurCibles resolveur;

    /**
     * Crée l'outil.
     *
     * @param resolveur pour retrouver la pièce demandée
     */
    public OutilCapteurs(ResolveurCibles resolveur) {
        this.resolveur = resolveur;
    }

    @Override
    public String getId() {
        return "lire_capteurs";
    }

    @Override
    public String getDescription() {
        return "Lit les capteurs de la maison ou d'une pièce : température, humidité, luminosité, "
                + "mouvement, ouverture des portes et fenêtres, fumée.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of(
                ParametreOutil.texte("piece", "Nom de la pièce. Absent = toute la maison.", false),
                ParametreOutil.choix("grandeur", "Ce qu'on veut mesurer. Absent = tous les capteurs.", false,
                        List.of("temperature", "humidite", "luminosite", "mouvement", "ouverture", "fumee")));
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        Optional<TypeAppareil> type = arguments.texte("grandeur").map(g -> {
            TypeAppareil t = GRANDEURS.get(Texte.normaliser(g));
            if (t == null) {
                throw new ArgumentInvalideException("Grandeur inconnue : « " + g + " »");
            }
            return t;
        });
        List<ElementMaison> zones = arguments.texte("piece").map(resolveur::zones).orElse(List.of(resolveur.getMaison()));
        List<String> mesures = zones.stream().flatMap(z -> z.getAppareils().stream()).distinct()
                .filter(a -> a instanceof Capteur<?>)
                .filter(a -> type.isEmpty() || a.getType() == type.get())
                .map(a -> a.getNom() + " : " + a.getDetails())
                .toList();
        if (mesures.isEmpty()) {
            String zone = ResolveurCibles.noms(zones.stream().map(ElementMaison::getNom).toList());
            return ResultatOutil.information("Aucun capteur " + type.map(t -> "« " + t.getLibelle() + " » ").orElse("")
                    + "dans " + zone + ".");
        }
        return ResultatOutil.information(String.join("\n", mesures));
    }
}
