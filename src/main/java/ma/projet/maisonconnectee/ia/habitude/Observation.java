package ma.projet.maisonconnectee.ia.habitude;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import ma.projet.maisonconnectee.consommation.Enregistrement;
import ma.projet.maisonconnectee.domain.Maison;

/**
 * Ce que les stratégies de suggestion ont observé sur une période (T8.5) : la maison, son journal
 * d'activité et sa consommation créneau par créneau.
 *
 * @param maison          la maison observée
 * @param journal         le journal des changements et des mouvements
 * @param enregistrements la consommation de la période, par créneau de 5 minutes
 * @param debut           début de la période observée
 * @param fin             fin de la période observée
 */
public record Observation(Maison maison, JournalActivite journal, List<Enregistrement> enregistrements,
                          LocalDateTime debut, LocalDateTime fin) {

    /**
     * Vérifie l'observation et copie la liste.
     *
     * @throws NullPointerException si un champ est {@code null}
     */
    public Observation {
        Objects.requireNonNull(maison);
        Objects.requireNonNull(journal);
        enregistrements = List.copyOf(enregistrements);
        Objects.requireNonNull(debut);
        Objects.requireNonNull(fin);
    }

    /**
     * Compte les jours (même entamés) couverts par la période.
     *
     * @return le nombre de dates entre le début et la fin, comprises
     */
    public long nombreJours() {
        return ChronoUnit.DAYS.between(debut.toLocalDate(), fin.toLocalDate()) + 1;
    }

    /**
     * Compte les jours où la période couvre une plage horaire, au moins en partie. Par exemple,
     * une observation commencée à 18 h ne compte pas le premier jour pour la plage 9 h – 17 h.
     *
     * @param de début de la plage
     * @param a  fin de la plage (après le début, dans la même journée)
     * @return le nombre de jours concernés
     */
    public long joursCouvrant(LocalTime de, LocalTime a) {
        long jours = 0;
        for (LocalDate d = debut.toLocalDate(); !d.isAfter(fin.toLocalDate()); d = d.plusDays(1)) {
            if (debut.isBefore(d.atTime(a)) && fin.isAfter(d.atTime(de))) {
                jours++;
            }
        }
        return jours;
    }
}
