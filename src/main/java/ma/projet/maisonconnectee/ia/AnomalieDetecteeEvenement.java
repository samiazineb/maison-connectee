package ma.projet.maisonconnectee.ia;

import java.time.LocalDateTime;

import ma.projet.maisonconnectee.simulation.Evenement;

/**
 * Publié sur le bus quand une nouvelle anomalie de consommation vient d'être détectée (T11.3).
 *
 * @param episode l'épisode anormal (heures consécutives et causes probables)
 * @param instant l'heure simulée de la détection
 */
public record AnomalieDetecteeEvenement(ServiceIA.Episode episode, LocalDateTime instant) implements Evenement {
}
