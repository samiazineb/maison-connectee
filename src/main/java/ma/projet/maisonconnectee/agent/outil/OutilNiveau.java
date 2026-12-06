package ma.projet.maisonconnectee.agent.outil;

import java.util.List;
import java.util.Optional;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.ArgumentInvalideException;
import ma.projet.maisonconnectee.agent.Famille;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResolveurCibles;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.domain.action.ReglerNiveauAction;
import ma.projet.maisonconnectee.domain.capacite.Variable;

/**
 * Règle un niveau de 0 à 100 % : intensité d'une lampe à variateur, ouverture d'un volet,
 * vitesse d'un ventilateur (T9.1).
 */
public class OutilNiveau implements OutilAgent {

    private final ResolveurCibles resolveur;

    /**
     * Crée l'outil.
     *
     * @param resolveur pour retrouver les appareils visés
     */
    public OutilNiveau(ResolveurCibles resolveur) {
        this.resolveur = resolveur;
    }

    @Override
    public String getId() {
        return "regler_niveau";
    }

    @Override
    public String getDescription() {
        return "Règle un niveau de 0 à 100 % : intensité d'une lampe à variateur (tamiser la lumière), "
                + "ouverture d'un volet (0 = fermé), vitesse d'un ventilateur.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of(
                ParametreOutil.nombre("niveau", "Le niveau voulu, de 0 à 100 %.", true, 0, 100),
                ParametreOutil.texte("piece", "Nom de la pièce. Absent = toute la maison.", false),
                ParametreOutil.texte("appareil", "Nom exact d'un appareil précis.", false),
                ParametreOutil.choix("famille", "Famille visée. Par défaut : lumiere.", false,
                        List.of(Famille.LUMIERE.getId(), Famille.VOLET.getId(), Famille.VENTILATION.getId())));
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        double valeur = arguments.nombreObligatoire("niveau");
        if (valeur < 0 || valeur > 100) {
            throw new ArgumentInvalideException("Le niveau doit être entre 0 et 100 % (reçu : " + valeur + ").");
        }
        int niveau = (int) Math.round(valeur);
        Optional<Famille> famille = arguments.texte("famille").map(f -> Famille.parId(f)
                .orElseThrow(() -> new ArgumentInvalideException("Famille inconnue : « " + f + " »")));
        List<Appareil> cibles = resolveur.cibles(arguments.texte("piece"), arguments.texte("appareil"), famille,
                Famille.LUMIERE, Variable.class::isInstance, "régler");
        for (Appareil appareil : cibles) {
            reglage((Appareil & Variable) appareil, niveau).executer();
        }
        return ResultatOutil.action("Réglé à " + niveau + " % : " + ResolveurCibles.nomsAppareils(cibles) + ".");
    }

    // Méthode générique : elle « capture » le type intersection Appareil & Variable.
    private static <A extends Appareil & Variable> Action reglage(A appareil, int niveau) {
        return new ReglerNiveauAction<>(appareil, niveau);
    }
}
