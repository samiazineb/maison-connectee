package ma.projet.maisonconnectee.ui.plan;

import java.util.List;
import java.util.Locale;

import javafx.scene.paint.Color;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capacite.Reglable;
import ma.projet.maisonconnectee.domain.capacite.Variable;
import ma.projet.maisonconnectee.domain.capteur.Capteur;
import ma.projet.maisonconnectee.domain.capteur.CapteurMouvement;
import ma.projet.maisonconnectee.domain.capteur.CapteurNumerique;
import ma.projet.maisonconnectee.domain.capteur.CapteurOuverture;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import ma.projet.maisonconnectee.domain.capteur.DetecteurFumee;
import ma.projet.maisonconnectee.ui.modele.AppareilVM;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Zone;

/**
 * Ce que les deux vues du jumeau numérique (2D et 3D) ont en commun : lire l'état visuel d'un
 * appareil et le piloter au clic. Le plan et la maquette réagissent ainsi exactement pareil.
 *
 * <p>Le pilotage passe par le {@link AppareilVM} (MVVM) : c'est lui qui applique le changement au
 * vrai appareil du domaine, comme dans la vue « Pièces ».
 */
final class Pilotage {

    /** État d'un appareil, tel qu'on le montre sur le plan. */
    enum Etat {
        LUMIERE, MARCHE, ARRET, CAPTEUR, PRESENCE, ALERTE, OUVERT,
        VERROUILLE, DEVERROUILLE, VOLET_OUVERT, VOLET_FERME
    }

    // Échelle de couleurs du calque thermique : froid (bleu) -> chaud (rouge).
    private static final double[] PALIERS = {10, 16, 20, 24, 28};
    private static final Color[] COULEURS = {
        Color.web("#3b82f6"), Color.web("#22d3ee"), Color.web("#a3e635"), Color.web("#fb923c"), Color.web("#ef4444")
    };

    private Pilotage() {
    }

    /**
     * @param a un appareil
     * @return son état visuel actuel
     */
    static Etat etat(Appareil a) {
        if (a instanceof Serrure s) {
            return s.estVerrouillee() ? Etat.VERROUILLE : Etat.DEVERROUILLE;
        }
        if (a instanceof Volet v) {
            return v.estFerme() ? Etat.VOLET_FERME : Etat.VOLET_OUVERT;
        }
        if (a instanceof DetecteurFumee d) {
            return d.fumeeDetectee() ? Etat.ALERTE : Etat.CAPTEUR;
        }
        if (a instanceof CapteurMouvement m) {
            return m.mouvementDetecte() ? Etat.PRESENCE : Etat.CAPTEUR;
        }
        if (a instanceof CapteurOuverture o) {
            return o.estOuvert() ? Etat.OUVERT : Etat.CAPTEUR;
        }
        if (a instanceof Capteur<?>) {
            return Etat.CAPTEUR;
        }
        if (a instanceof Allumable al && al.estAllume()) {
            return estLampe(a) ? Etat.LUMIERE : Etat.MARCHE;
        }
        return Etat.ARRET;
    }

    /**
     * @param a un appareil
     * @return {@code true} si c'est une lampe (elle éclaire le sol quand elle est allumée)
     */
    static boolean estLampe(Appareil a) {
        return a.getType() == TypeAppareil.LAMPE || a.getType() == TypeAppareil.LAMPE_VARIABLE;
    }

    /**
     * @param vm un appareil
     * @return {@code true} si un clic sur le plan peut le piloter
     */
    static boolean estPilotable(AppareilVM vm) {
        return vm.estSerrure() || vm.getAppareil() instanceof Volet || vm.estAllumable();
    }

    /**
     * Pilote un appareil au clic : allume/éteint, verrouille/déverrouille, ouvre/ferme.
     *
     * @param vm l'appareil
     */
    static void piloter(AppareilVM vm) {
        if (vm.estSerrure()) {
            vm.verrouilleProperty().set(!vm.verrouilleProperty().get());
        } else if (vm.getAppareil() instanceof Volet) {
            vm.niveauProperty().set(vm.niveauProperty().get() > 0 ? 0 : 100);
        } else if (vm.estAllumable()) {
            vm.allumeProperty().set(!vm.allumeProperty().get());
        }
    }

    /**
     * @param a un appareil
     * @return la force de l'éclairage d'une lampe, de 0 (éteinte) à 1 (pleine puissance)
     */
    static double intensite(Appareil a) {
        if (!estLampe(a) || !(a instanceof Allumable al) || !al.estAllume()) {
            return 0;
        }
        if (a instanceof Variable v) {
            return Math.max(0.2, v.getNiveau() / 100.0);
        }
        return 1;
    }

    /**
     * Petite valeur affichée sous un appareil (mesure d'un capteur, consigne...).
     *
     * @param vm l'appareil
     * @return le texte, ou {@code null} s'il n'y a rien à afficher
     */
    static String valeurCourte(AppareilVM vm) {
        Appareil a = vm.getAppareil();
        if (a instanceof CapteurNumerique || a instanceof CapteurOuverture) {
            return vm.detailsProperty().get();
        }
        if (a instanceof DetecteurFumee d) {
            return d.fumeeDetectee() ? Messages.t("plan.fumee") : null;
        }
        if (a instanceof CapteurMouvement m) {
            return m.mouvementDetecte() ? Messages.t("plan.presence") : null;
        }
        if (a instanceof Reglable r && a instanceof Allumable al && al.estAllume()) {
            return String.format(Locale.ROOT, "%.1f %s", r.getValeurCible(), r.getUnite());
        }
        return null;
    }

    /**
     * @param vm l'appareil
     * @return le texte de l'infobulle : nom, type, état et action possible
     */
    static String infobulle(AppareilVM vm) {
        Appareil a = vm.getAppareil();
        StringBuilder texte = new StringBuilder(a.getNom()).append('\n').append(Libelles.type(a.getType()));
        if (a instanceof Allumable al) {
            texte.append(" · ").append(Messages.t(al.estAllume() ? "etat.ALLUME" : "etat.ETEINT"));
        }
        String details = vm.detailsProperty().get();
        if (details != null && !details.isBlank()) {
            texte.append(" · ").append(details);
        }
        return texte.append('\n').append(action(vm)).toString();
    }

    private static String action(AppareilVM vm) {
        if (vm.estSerrure()) {
            return Messages.t("plan.clic.serrure");
        }
        if (vm.getAppareil() instanceof Volet) {
            return Messages.t("plan.clic.volet");
        }
        if (vm.estAllumable()) {
            return Messages.t("plan.clic.allumer");
        }
        return Messages.t("plan.clic.capteur");
    }

    /**
     * @param zone une pièce du plan
     * @param appareils les appareils de la maison
     * @return le capteur de température de cette pièce, ou {@code null} si elle n'en a pas
     */
    static CapteurTemperature capteurTemperature(Zone zone, List<AppareilVM> appareils) {
        for (AppareilVM vm : appareils) {
            Appareil a = vm.getAppareil();
            if (a instanceof CapteurTemperature t
                    && a.getPiece().map(p -> p.getNom().equals(zone.piece())).orElse(false)) {
                return t;
            }
        }
        return null;
    }

    /**
     * @param temperature une température (°C)
     * @return sa couleur sur le calque thermique (bleu = froid, rouge = chaud)
     */
    static Color couleurThermique(double temperature) {
        if (temperature <= PALIERS[0]) {
            return COULEURS[0];
        }
        for (int i = 1; i < PALIERS.length; i++) {
            if (temperature <= PALIERS[i]) {
                double t = (temperature - PALIERS[i - 1]) / (PALIERS[i] - PALIERS[i - 1]);
                return COULEURS[i - 1].interpolate(COULEURS[i], t);
            }
        }
        return COULEURS[COULEURS.length - 1];
    }
}
