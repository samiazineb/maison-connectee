package ma.projet.maisonconnectee.regle.condition;

import java.time.LocalDateTime;
import java.util.Objects;

import ma.projet.maisonconnectee.domain.capteur.CapteurBinaire;

/**
 * Condition sur un capteur qui répond par oui ou non : mouvement détecté, porte ouverte, fumée
 * détectée (T6.2).
 *
 * <p>C'est elle qui sert dans la règle d'exemple du projet : « SI mouvement dans le couloir la
 * nuit ALORS allumer la lampe du couloir ». On peut aussi attendre l'absence de détection
 * (« aucun mouvement »).
 */
public class ConditionDetection implements Condition {

    private final CapteurBinaire capteur;
    private final boolean detectionAttendue;

    /**
     * Crée la condition « le capteur détecte quelque chose ».
     *
     * @param capteur le capteur surveillé
     * @throws NullPointerException si le capteur est {@code null}
     */
    public ConditionDetection(CapteurBinaire capteur) {
        this(capteur, true);
    }

    /**
     * Crée la condition « le capteur détecte quelque chose » ou « le capteur ne détecte rien ».
     *
     * @param capteur           le capteur surveillé
     * @param detectionAttendue {@code true} pour « détecte », {@code false} pour « ne détecte rien »
     * @throws NullPointerException si le capteur est {@code null}
     */
    public ConditionDetection(CapteurBinaire capteur, boolean detectionAttendue) {
        this.capteur = Objects.requireNonNull(capteur, "Le capteur est obligatoire");
        this.detectionAttendue = detectionAttendue;
    }

    @Override
    public boolean estVerifiee(LocalDateTime instant) {
        return capteur.getMesure() == detectionAttendue;
    }

    @Override
    public String decrire() {
        return "« " + capteur.getNom() + " » : " + texte(capteur, detectionAttendue);
    }

    /**
     * Retourne le capteur surveillé.
     *
     * @return le capteur
     */
    public CapteurBinaire getCapteur() {
        return capteur;
    }

    /**
     * Indique ce que la condition attend du capteur.
     *
     * @return {@code true} si elle attend une détection, {@code false} si elle attend l'absence de détection
     */
    public boolean isDetectionAttendue() {
        return detectionAttendue;
    }

    @Override
    public String toString() {
        return decrire();
    }

    /**
     * Donne les mots qui décrivent ce qu'un capteur détecte ou non. L'écran des règles (T6.4)
     * s'en sert pour proposer les choix d'une condition de détection.
     *
     * @param capteur   le capteur
     * @param detection {@code true} pour « détecte », {@code false} pour « ne détecte rien »
     * @return par exemple {@code "mouvement détecté"} ou {@code "aucun mouvement"}
     */
    public static String texte(CapteurBinaire capteur, boolean detection) {
        return switch (capteur.getType()) {
            case CAPTEUR_MOUVEMENT -> detection ? "mouvement détecté" : "aucun mouvement";
            case CAPTEUR_OUVERTURE -> detection ? "ouvert" : "fermé";
            case DETECTEUR_FUMEE -> detection ? "fumée détectée" : "air sain";
            default -> detection ? "détection" : "aucune détection";
        };
    }
}
