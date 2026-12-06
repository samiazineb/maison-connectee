package ma.projet.maisonconnectee.ia.habitude;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ma.projet.maisonconnectee.consommation.Enregistrement;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.ia.ProfilConsommation;

/**
 * Calculs d'usage tirés de l'historique de consommation et du journal (T8.2, T8.5) : combien
 * d'heures un appareil a fonctionné en plein jour, ou dans une pièce vide.
 *
 * <p>L'historique donne l'énergie de chaque appareil par créneau de 5 minutes ; divisée par la
 * puissance de l'appareil, elle donne sa durée de marche (énergie = puissance × durée).
 */
public final class Usages {

    /** Une pièce est vide quand aucun mouvement n'y a été détecté depuis cette durée. */
    public static final Duration VIDE_DEPUIS = Duration.ofMinutes(15);
    /** Les appareils qui n'ont pas de raison de fonctionner dans une pièce vide. */
    public static final Set<TypeAppareil> TYPES_LIES_A_LA_PRESENCE = EnumSet.of(TypeAppareil.LAMPE,
            TypeAppareil.LAMPE_VARIABLE, TypeAppareil.CHAUFFAGE, TypeAppareil.CLIMATISEUR, TypeAppareil.VENTILATEUR);

    private Usages() {
        // Classe utilitaire.
    }

    /**
     * Calcule les heures de marche en plein jour (de 9 h à 17 h), par appareil et par jour.
     *
     * @param enregistrements les créneaux de l'historique
     * @return appareil → (jour → heures de marche en plein jour)
     */
    public static Map<Appareil, Map<LocalDate, Double>> heuresPleinJour(List<Enregistrement> enregistrements) {
        Map<Appareil, Map<LocalDate, Double>> resultat = new HashMap<>();
        for (Enregistrement e : enregistrements) {
            int heure = e.creneau().getHour();
            double kw = e.appareil().getPuissanceNominale() / 1000;
            if (heure >= ProfilConsommation.DEBUT_PLEIN_JOUR && heure < ProfilConsommation.FIN_PLEIN_JOUR && kw > 0) {
                resultat.computeIfAbsent(e.appareil(), a -> new HashMap<>())
                        .merge(e.creneau().toLocalDate(), e.energieKwh() / kw, Double::sum);
            }
        }
        return resultat;
    }

    /**
     * Calcule, pour chaque lampe, chauffage, clim ou ventilateur d'une pièce surveillée, ses heures
     * de marche pendant que la pièce était vide (aucun mouvement depuis au moins 15 minutes).
     *
     * @param enregistrements les créneaux de l'historique
     * @param journal         le journal, qui connaît les mouvements détectés
     * @return appareil → heures de marche dans une pièce vide (seuls les appareils concernés y sont)
     */
    public static Map<Appareil, Double> heuresPieceVide(List<Enregistrement> enregistrements, JournalActivite journal) {
        Map<Appareil, Double> resultat = new HashMap<>();
        for (Enregistrement e : enregistrements) {
            Appareil appareil = e.appareil();
            Piece piece = appareil.getPiece().orElse(null);
            double kw = appareil.getPuissanceNominale() / 1000;
            if (piece == null || kw <= 0 || !TYPES_LIES_A_LA_PRESENCE.contains(appareil.getType())
                    || !journal.estSurveillee(piece)) {
                continue;
            }
            // Le créneau est « vide » si aucun mouvement n'a été vu depuis 15 min avant son début jusqu'à sa fin.
            LocalDateTime debutVide = e.creneau().minus(VIDE_DEPUIS);
            if (debutVide.isBefore(journal.getDebut())) {
                continue; // on ne sait pas ce qui se passait avant le début du journal
            }
            LocalDateTime finCreneau = e.creneau().plus(HistoriqueConsommation.CRENEAU);
            boolean vide = journal.dernierMouvement(piece, finCreneau).map(m -> m.isBefore(debutVide)).orElse(true);
            if (vide) {
                resultat.merge(appareil, e.energieKwh() / kw, Double::sum);
            }
        }
        return resultat;
    }

    /**
     * Calcule le nombre d'heures où un chauffage et un climatiseur ont fonctionné en même temps.
     *
     * @param enregistrements les créneaux de l'historique
     * @return le nombre d'heures (par pas de 5 minutes)
     */
    public static double heuresChauffageEtClim(List<Enregistrement> enregistrements) {
        Map<LocalDateTime, Set<TypeAppareil>> typesParCreneau = new HashMap<>();
        for (Enregistrement e : enregistrements) {
            TypeAppareil type = e.appareil().getType();
            if ((type == TypeAppareil.CHAUFFAGE || type == TypeAppareil.CLIMATISEUR) && e.energieKwh() > 0) {
                typesParCreneau.computeIfAbsent(e.creneau(), c -> EnumSet.noneOf(TypeAppareil.class)).add(type);
            }
        }
        long creneaux = typesParCreneau.values().stream().filter(types -> types.size() == 2).count();
        return creneaux * HistoriqueConsommation.CRENEAU.toMinutes() / 60.0;
    }
}
