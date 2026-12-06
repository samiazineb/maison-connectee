package ma.projet.maisonconnectee.regle;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.NoSuchElementException;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.capteur.CapteurMouvement;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import ma.projet.maisonconnectee.domain.capteur.DetecteurFumee;
import ma.projet.maisonconnectee.regle.condition.Comparateur;
import ma.projet.maisonconnectee.regle.condition.ConditionDetection;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionHeure;
import ma.projet.maisonconnectee.regle.condition.ConditionSeuil;

/**
 * Les règles prêtes à l'emploi de la maison de démonstration (T6.3).
 *
 * <p>« Lumière de nuit » est la règle de la validation du projet : « SI mouvement la nuit ALORS
 * lampe du couloir ». Avec « Extinction du couloir », elle forme une vraie minuterie : la lampe
 * s'allume au passage et s'éteint toute seule quand le couloir est vide depuis 10 minutes.
 */
public final class ReglesDemo {

    /** Début de la nuit pour « Lumière de nuit ». */
    public static final LocalTime DEBUT_NUIT = LocalTime.of(22, 0);
    /** Fin de la nuit pour « Lumière de nuit ». */
    public static final LocalTime FIN_NUIT = LocalTime.of(6, 0);

    private ReglesDemo() {
        // Classe utilitaire.
    }

    /**
     * Crée les règles d'exemple pour une maison construite par
     * {@link ma.projet.maisonconnectee.domain.MaisonDemo}.
     *
     * @param maison la maison de démonstration
     * @return « Lumière de nuit », « Extinction du couloir », « Alerte fumée »,
     *         « Rafraîchir le salon » et « Clim au repos »
     */
    public static List<Regle> creer(Maison maison) {
        CapteurMouvement mouvementCouloir = trouver(maison, "Mouvement couloir", CapteurMouvement.class);
        Appareil lampeCouloir = trouver(maison, "Lampe du couloir", Appareil.class);
        CapteurTemperature temperatureSalon = trouver(maison, "Température salon", CapteurTemperature.class);
        Appareil clim = trouver(maison, "Climatiseur du salon", Appareil.class);

        // « lampe éteinte » : la règle n'agit que si elle change quelque chose.
        Regle lumiereDeNuit = new Regle("Lumière de nuit",
                new ConditionDetection(mouvementCouloir)
                        .et(new ConditionHeure(DEBUT_NUIT, FIN_NUIT))
                        .et(new ConditionEtatAppareil(lampeCouloir, EtatAppareil.ETEINT)),
                new ActionAppareil(lampeCouloir, Operation.ALLUMER));

        // « depuis » : le couloir doit être vide (et la lampe allumée) 10 minutes d'affilée.
        Regle extinction = new Regle("Extinction du couloir",
                new ConditionDetection(mouvementCouloir, false)
                        .et(new ConditionEtatAppareil(lampeCouloir, EtatAppareil.ALLUME))
                        .depuis(Duration.ofMinutes(10)),
                new ActionAppareil(lampeCouloir, Operation.ETEINDRE),
                Priorite.BASSE, Duration.ofMinutes(10));

        // Sécurité : priorité haute, elle passe avant toutes les autres règles.
        Regle alerteFumee = new Regle("Alerte fumée",
                new ConditionDetection(trouver(maison, "Détecteur de fumée cuisine", DetecteurFumee.class))
                        .ou(new ConditionDetection(trouver(maison, "Détecteur de fumée couloir", DetecteurFumee.class))),
                new ActionAppareil(trouver(maison, "Alarme", Appareil.class), Operation.ALLUMER),
                Priorite.HAUTE, Duration.ofMinutes(1));

        // Deux seuils différents (23 et 21 °C) : la clim ne s'allume et ne s'éteint pas sans arrêt
        // quand la température hésite autour d'une seule valeur.
        Regle rafraichir = new Regle("Rafraîchir le salon",
                new ConditionSeuil(temperatureSalon, Comparateur.SUPERIEUR, 23)
                        .et(new ConditionEtatAppareil(clim, EtatAppareil.ETEINT)),
                new ActionAppareil(clim, Operation.ALLUMER),
                Priorite.NORMALE, Duration.ofMinutes(15));

        Regle climAuRepos = new Regle("Clim au repos",
                new ConditionSeuil(temperatureSalon, Comparateur.INFERIEUR, 21)
                        .et(new ConditionEtatAppareil(clim, EtatAppareil.ALLUME)),
                new ActionAppareil(clim, Operation.ETEINDRE),
                Priorite.NORMALE, Duration.ofMinutes(15));

        return List.of(lumiereDeNuit, extinction, alerteFumee, rafraichir, climAuRepos);
    }

    // Cherche un appareil par son nom dans toute la maison, avec le type attendu.
    private static <T> T trouver(Maison maison, String nom, Class<T> type) {
        return maison.getAppareils().stream()
                .filter(a -> a.getNom().equals(nom))
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appareil introuvable : " + nom));
    }
}
