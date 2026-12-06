package ma.projet.maisonconnectee.ia.habitude;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.Formats;
import ma.projet.maisonconnectee.ia.habitude.JournalActivite.Changement;
import ma.projet.maisonconnectee.ia.habitude.JournalActivite.Origine;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.condition.Condition;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionHeure;

/**
 * Habitude « je fais la même chose à la même heure » (T8.5).
 *
 * <p>On regroupe les gestes faits <b>à la main</b> (allumer une lampe, fermer un volet...) par
 * appareil et par opération, puis on cherche l'heure de la journée qui revient : au moins
 * 2 jours, et au moins un jour observé sur deux, à moins d'une heure d'écart. On propose alors
 * une règle qui fait ce geste tous les jours à cette heure (la médiane, arrondie à 5 minutes).
 */
final class SuggestionRoutine implements StrategieSuggestion {

    static final int JOURS_MINIMUM = 2;
    static final double PROPORTION_MINIMALE = 0.5;
    static final int TOLERANCE_MINUTES = 60;
    static final Duration FENETRE = Duration.ofMinutes(30);

    private record Geste(Appareil appareil, Operation operation) {
    }

    @Override
    public List<SuggestionRegle> suggerer(Observation observation) {
        Map<Geste, List<Changement>> parGeste = new LinkedHashMap<>();
        for (Changement c : observation.journal().changements(observation.debut(), observation.fin())) {
            if (c.origine() == Origine.MANUELLE) {
                parGeste.computeIfAbsent(new Geste(c.appareil(), c.operation()), g -> new ArrayList<>()).add(c);
            }
        }
        long jours = observation.nombreJours();
        List<SuggestionRegle> suggestions = new ArrayList<>();
        for (Map.Entry<Geste, List<Changement>> e : parGeste.entrySet()) {
            List<Changement> habitude = unParJour(meilleurGroupe(e.getValue()));
            if (habitude.size() < JOURS_MINIMUM || habitude.size() < PROPORTION_MINIMALE * jours) {
                continue;
            }
            suggestions.add(suggestion(e.getKey().appareil(), e.getKey().operation(), habitude, jours));
        }
        return suggestions;
    }

    private static SuggestionRegle suggestion(Appareil appareil, Operation operation, List<Changement> habitude, long jours) {
        int[] minutes = habitude.stream().mapToInt(c -> minuteDuJour(c.instant())).sorted().toArray();
        int mediane = minutes.length % 2 == 1 ? minutes[minutes.length / 2]
                : (minutes[minutes.length / 2 - 1] + minutes[minutes.length / 2]) / 2;
        int arrondie = (int) (Math.round(mediane / 5.0) * 5) % (24 * 60);
        LocalTime heure = LocalTime.of(arrondie / 60, arrondie % 60);

        Condition condition = new ConditionHeure(heure, heure.plus(FENETRE));
        // Pour une lampe ou un radiateur, la règle n'agit que si c'est utile.
        if (operation == Operation.ALLUMER) {
            condition = condition.et(new ConditionEtatAppareil(appareil, EtatAppareil.ETEINT));
        } else if (operation == Operation.ETEINDRE) {
            condition = condition.et(new ConditionEtatAppareil(appareil, EtatAppareil.ALLUME));
        }
        Regle regle = new Regle("Routine " + heure + " — " + operation.getVerbe() + " " + appareil.getNom(),
                condition, new ActionAppareil(appareil, operation), Priorite.NORMALE, Duration.ofMinutes(5));
        String horaires = habitude.stream().map(c -> Formats.heure(c.instant())).collect(Collectors.joining(", "));
        String justification = "Vous l'avez fait vous-même " + habitude.size() + " jours sur " + Math.max(jours, habitude.size())
                + ", toujours vers " + heure + " (" + horaires + ").";
        return new SuggestionRegle(operation.getVerbe() + " « " + appareil.getNom() + " » chaque jour à " + heure,
                justification, regle, appareil, operation);
    }

    // Le groupe de gestes faits à moins d'une heure d'écart dans la journée qui couvre le plus de jours différents.
    private static List<Changement> meilleurGroupe(List<Changement> gestes) {
        List<Changement> tries = gestes.stream().sorted(Comparator.comparingInt(c -> minuteDuJour(c.instant()))).toList();
        List<Changement> meilleur = List.of();
        long meilleursJours = 0;
        for (Changement premier : tries) {
            int debut = minuteDuJour(premier.instant());
            List<Changement> groupe = tries.stream()
                    .filter(c -> minuteDuJour(c.instant()) >= debut && minuteDuJour(c.instant()) < debut + TOLERANCE_MINUTES)
                    .toList();
            long joursDistincts = groupe.stream().map(c -> c.instant().toLocalDate()).distinct().count();
            if (joursDistincts > meilleursJours) {
                meilleur = groupe;
                meilleursJours = joursDistincts;
            }
        }
        return meilleur;
    }

    // Un seul geste par jour (le premier) : refaire deux fois le même geste un soir ne fait pas deux jours.
    private static List<Changement> unParJour(List<Changement> groupe) {
        Map<LocalDate, Changement> parJour = new LinkedHashMap<>();
        groupe.stream().sorted(Comparator.comparing(Changement::instant))
                .forEach(c -> parJour.putIfAbsent(c.instant().toLocalDate(), c));
        return new ArrayList<>(parJour.values());
    }

    private static int minuteDuJour(LocalDateTime instant) {
        return instant.getHour() * 60 + instant.getMinute();
    }
}
