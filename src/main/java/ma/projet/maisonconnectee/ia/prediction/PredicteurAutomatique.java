package ma.projet.maisonconnectee.ia.prediction;

import java.util.List;

import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Predicteur;
import ma.projet.maisonconnectee.ia.SerieTemporelle;

/**
 * Un prédicteur qui choisit tout seul le meilleur modèle parmi plusieurs (T8.4).
 *
 * <p>Avant chaque prédiction, il teste chaque candidat sur la dernière journée connue (voir
 * {@link Evaluateur}) et confie la prédiction à celui qui s'est le moins trompé (plus petite
 * RMSE). C'est une <b>sélection de modèle par validation</b>, comme en apprentissage automatique.
 *
 * <p>Il est lui-même un {@link Predicteur} : pour le reste de l'application, c'est un modèle
 * comme un autre (le pattern Strategy permet de combiner des stratégies entre elles).
 */
public class PredicteurAutomatique implements Predicteur {

    private final List<Predicteur> candidats;

    /**
     * Crée le prédicteur.
     *
     * @param candidats les modèles à comparer ; le premier sert tant qu'on ne peut pas encore les
     *                  tester (moins de deux jours d'historique)
     * @throws IllegalArgumentException si la liste est vide
     */
    public PredicteurAutomatique(List<Predicteur> candidats) {
        this.candidats = List.copyOf(candidats);
        if (this.candidats.isEmpty()) {
            throw new IllegalArgumentException("Il faut au moins un modèle candidat");
        }
    }

    @Override
    public String getNom() {
        return "Automatique (le plus précis)";
    }

    @Override
    public String decrire() {
        return "Teste chaque modèle sur la dernière journée connue et utilise celui qui se trompe le moins (RMSE).";
    }

    /**
     * Choisit le modèle qui se serait le moins trompé sur la dernière journée de l'historique.
     *
     * @param historique les valeurs passées
     * @return le meilleur candidat, ou le premier si aucun ne peut encore être testé
     */
    public Predicteur choisir(SerieTemporelle historique) {
        int parJour = historique.pointsParJour();
        Predicteur meilleur = null;
        double plusPetiteErreur = Double.POSITIVE_INFINITY;
        for (Predicteur candidat : candidats) {
            try {
                double erreur = Evaluateur.tester(candidat, historique, parJour).rmse();
                if (erreur < plusPetiteErreur) {
                    meilleur = candidat;
                    plusPetiteErreur = erreur;
                }
            } catch (AnalyseImpossibleException e) {
                // Ce candidat ne peut pas encore être testé : on passe au suivant.
            }
        }
        return meilleur != null ? meilleur : candidats.get(0);
    }

    @Override
    public SerieTemporelle predire(SerieTemporelle historique, int horizon) {
        return choisir(historique).predire(historique, horizon);
    }

    /**
     * Retourne les modèles comparés.
     *
     * @return une liste non modifiable
     */
    public List<Predicteur> getCandidats() {
        return candidats;
    }

    @Override
    public String toString() {
        return getNom();
    }
}
