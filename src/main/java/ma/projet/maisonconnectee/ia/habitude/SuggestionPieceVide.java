package ma.projet.maisonconnectee.ia.habitude;

import static ma.projet.maisonconnectee.ia.Formats.heures;
import static ma.projet.maisonconnectee.ia.Formats.kwh;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.capteur.CapteurMouvement;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.condition.ConditionDetection;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;

/**
 * Habitude « on oublie d'éteindre en quittant la pièce » (T8.5).
 *
 * <p>Si une lampe, un chauffage, une clim ou un ventilateur a fonctionné au moins 1 h (en tout)
 * alors que sa pièce était vide, on propose la minuterie que la règle « Extinction du couloir »
 * fait déjà pour le couloir : « SI aucun mouvement ET appareil allumé, depuis 15 min, ALORS
 * l'éteindre ».
 */
final class SuggestionPieceVide implements StrategieSuggestion {

    static final double HEURES_MINIMALES = 1.0;
    static final Duration DELAI = Duration.ofMinutes(15);

    @Override
    public List<SuggestionRegle> suggerer(Observation observation) {
        List<SuggestionRegle> suggestions = new ArrayList<>();
        List<Map.Entry<Appareil, Double>> heuresVides = Usages.heuresPieceVide(observation.enregistrements(),
                observation.journal()).entrySet().stream().sorted(Comparator.comparing(e -> e.getKey().getNom())).toList();
        for (Map.Entry<Appareil, Double> e : heuresVides) {
            Appareil appareil = e.getKey();
            double heures = e.getValue();
            Piece piece = appareil.getPiece().orElse(null);
            if (heures < HEURES_MINIMALES || piece == null) {
                continue;
            }
            List<CapteurMouvement> capteurs = piece.getAppareils(CapteurMouvement.class);
            if (capteurs.isEmpty()) {
                continue;
            }
            Regle regle = new Regle("Extinction auto — " + appareil.getNom(),
                    new ConditionDetection(capteurs.get(0), false)
                            .et(new ConditionEtatAppareil(appareil, EtatAppareil.ALLUME))
                            .depuis(DELAI),
                    new ActionAppareil(appareil, Operation.ETEINDRE), Priorite.BASSE, Duration.ofMinutes(10));
            String justification = "Il a fonctionné " + heures(heures) + " alors que personne n'était dans la pièce « "
                    + piece.getNom() + " » (aucun mouvement depuis 15 min), soit "
                    + kwh(heures * appareil.getPuissanceNominale() / 1000) + " consommés pour rien.";
            suggestions.add(new SuggestionRegle("Éteindre « " + appareil.getNom() + " » quand la pièce est vide",
                    justification, regle, appareil, Operation.ETEINDRE));
        }
        return suggestions;
    }
}
