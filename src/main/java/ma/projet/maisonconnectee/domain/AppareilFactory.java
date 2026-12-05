package ma.projet.maisonconnectee.domain;

import java.util.Objects;

import ma.projet.maisonconnectee.domain.actionneur.Alarme;
import ma.projet.maisonconnectee.domain.actionneur.Camera;
import ma.projet.maisonconnectee.domain.actionneur.Chauffage;
import ma.projet.maisonconnectee.domain.actionneur.Climatiseur;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.LampeVariable;
import ma.projet.maisonconnectee.domain.actionneur.Prise;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Thermostat;
import ma.projet.maisonconnectee.domain.actionneur.Ventilateur;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capteur.CapteurHumidite;
import ma.projet.maisonconnectee.domain.capteur.CapteurLuminosite;
import ma.projet.maisonconnectee.domain.capteur.CapteurMouvement;
import ma.projet.maisonconnectee.domain.capteur.CapteurOuverture;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import ma.projet.maisonconnectee.domain.capteur.DetecteurFumee;

/**
 * Fabrique d'appareils : crée le bon objet à partir d'un {@link TypeAppareil} (T1.6).
 *
 * <p>C'est le pattern <b>Factory</b>. Le reste du programme n'a plus besoin de connaître les
 * 17 classes concrètes ni d'écrire {@code new Lampe(...)}, {@code new Thermostat(...)}... :
 * il demande simplement {@code fabrique.creer(TypeAppareil.LAMPE, "Plafonnier")}. C'est très
 * utile quand le type n'est connu qu'à l'exécution, par exemple quand l'utilisateur choisit
 * un type d'appareil dans une liste de l'interface (phase 3) ou quand on recharge une maison
 * sauvegardée (phase 11).
 *
 * <p>Si on ajoute une nouvelle classe d'appareil, c'est le <b>seul</b> endroit à modifier
 * (en plus de l'enum) pour qu'elle soit disponible partout.
 */
public class AppareilFactory {

    /**
     * Crée un appareil du type demandé, avec un nom choisi.
     *
     * <p>Le {@code switch} n'a volontairement <b>pas</b> de branche {@code default} : Java
     * vérifie alors que <i>tous</i> les types de l'enum sont traités. Si on ajoute un type à
     * {@link TypeAppareil} sans l'ajouter ici, le projet ne compile plus : l'oubli est
     * impossible.
     *
     * @param type le type d'appareil voulu
     * @param nom  le nom de l'appareil, non vide
     * @return un nouvel appareil, éteint (allumé pour un capteur), pas encore installé dans
     *         une pièce
     * @throws NullPointerException     si le type ou le nom est {@code null}
     * @throws IllegalArgumentException si le nom est vide
     */
    public Appareil creer(TypeAppareil type, String nom) {
        Objects.requireNonNull(type, "Le type d'appareil est obligatoire");
        return switch (type) {
            // Actionneurs
            case LAMPE -> new Lampe(nom);
            case LAMPE_VARIABLE -> new LampeVariable(nom);
            case THERMOSTAT -> new Thermostat(nom);
            case CLIMATISEUR -> new Climatiseur(nom);
            case CHAUFFAGE -> new Chauffage(nom);
            case VOLET -> new Volet(nom);
            case PRISE -> new Prise(nom);
            case SERRURE -> new Serrure(nom);
            case CAMERA -> new Camera(nom);
            case VENTILATEUR -> new Ventilateur(nom);
            case ALARME -> new Alarme(nom);
            // Capteurs
            case CAPTEUR_TEMPERATURE -> new CapteurTemperature(nom);
            case CAPTEUR_HUMIDITE -> new CapteurHumidite(nom);
            case CAPTEUR_LUMINOSITE -> new CapteurLuminosite(nom);
            case CAPTEUR_MOUVEMENT -> new CapteurMouvement(nom);
            case CAPTEUR_OUVERTURE -> new CapteurOuverture(nom);
            case DETECTEUR_FUMEE -> new DetecteurFumee(nom);
        };
    }

    /**
     * Crée un appareil du type demandé, nommé d'après son type (par exemple « Lampe »).
     *
     * @param type le type d'appareil voulu
     * @return un nouvel appareil
     * @throws NullPointerException si le type est {@code null}
     */
    public Appareil creer(TypeAppareil type) {
        Objects.requireNonNull(type, "Le type d'appareil est obligatoire");
        return creer(type, type.getLibelle());
    }

    /**
     * Crée un appareil et l'installe directement dans une pièce.
     *
     * @param type  le type d'appareil voulu
     * @param nom   le nom de l'appareil
     * @param piece la pièce où l'installer
     * @return le nouvel appareil, déjà installé dans la pièce
     */
    public Appareil creerDans(Piece piece, TypeAppareil type, String nom) {
        Objects.requireNonNull(piece, "La pièce est obligatoire");
        return piece.ajouter(creer(type, nom));
    }
}
