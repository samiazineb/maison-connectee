package ma.projet.maisonconnectee.ia.habitude;

import static ma.projet.maisonconnectee.ia.Formats.heures;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionHeure;

/**
 * Habitude « la lampe reste allumée toute la journée » (T8.5).
 *
 * <p>Si une lampe est restée allumée au moins 2 h en plein jour (9 h – 17 h), au moins 2 jours,
 * on propose : « SI il est 9 h ET la lampe est allumée ALORS l'éteindre ». La règle n'agit
 * qu'une fois par matin (elle agit quand sa condition devient vraie) : on peut rallumer la lampe
 * ensuite si on en a besoin.
 */
final class SuggestionEclairage implements StrategieSuggestion {

    static final double HEURES_PAR_JOUR_MINIMALES = 2.0;
    static final int JOURS_MINIMUM = 2;
    static final LocalTime HEURE = LocalTime.of(ProfilConsommation.DEBUT_PLEIN_JOUR, 0);
    static final Duration FENETRE = Duration.ofMinutes(30);

    @Override
    public List<SuggestionRegle> suggerer(Observation observation) {
        List<SuggestionRegle> suggestions = new ArrayList<>();
        long joursObserves = observation.joursCouvrant(HEURE, LocalTime.of(ProfilConsommation.FIN_PLEIN_JOUR, 0));
        List<Map.Entry<Appareil, Map<LocalDate, Double>>> lampes = Usages.heuresPleinJour(observation.enregistrements())
                .entrySet().stream().sorted(Comparator.comparing(e -> e.getKey().getNom())).toList();
        for (Map.Entry<Appareil, Map<LocalDate, Double>> e : lampes) {
            Appareil lampe = e.getKey();
            if (lampe.getType() != TypeAppareil.LAMPE && lampe.getType() != TypeAppareil.LAMPE_VARIABLE) {
                continue;
            }
            List<Double> joursConcernes = e.getValue().values().stream()
                    .filter(h -> h >= HEURES_PAR_JOUR_MINIMALES).toList();
            if (joursConcernes.size() < JOURS_MINIMUM) {
                continue;
            }
            double moyenne = joursConcernes.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            Regle regle = new Regle("Extinction en journée — " + lampe.getNom(),
                    new ConditionHeure(HEURE, HEURE.plus(FENETRE)).et(new ConditionEtatAppareil(lampe, EtatAppareil.ALLUME)),
                    new ActionAppareil(lampe, Operation.ETEINDRE), Priorite.BASSE, Duration.ofMinutes(5));
            String justification = "Elle est restée allumée en plein jour " + joursConcernes.size() + " jour(s) sur "
                    + Math.max(joursObserves, joursConcernes.size()) + ", en moyenne " + heures(moyenne)
                    + " entre " + ProfilConsommation.DEBUT_PLEIN_JOUR + " h et " + ProfilConsommation.FIN_PLEIN_JOUR + " h.";
            suggestions.add(new SuggestionRegle("Éteindre « " + lampe.getNom() + " » chaque matin à "
                    + ProfilConsommation.DEBUT_PLEIN_JOUR + " h", justification, regle, lampe, Operation.ETEINDRE));
        }
        return suggestions;
    }
}
