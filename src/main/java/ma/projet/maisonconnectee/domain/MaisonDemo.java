package ma.projet.maisonconnectee.domain;

import static ma.projet.maisonconnectee.domain.TypeAppareil.ALARME;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CAMERA;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CAPTEUR_HUMIDITE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CAPTEUR_LUMINOSITE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CAPTEUR_MOUVEMENT;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CAPTEUR_OUVERTURE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CAPTEUR_TEMPERATURE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CHAUFFAGE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.CLIMATISEUR;
import static ma.projet.maisonconnectee.domain.TypeAppareil.DETECTEUR_FUMEE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.LAMPE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.LAMPE_VARIABLE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.PRISE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.SERRURE;
import static ma.projet.maisonconnectee.domain.TypeAppareil.THERMOSTAT;
import static ma.projet.maisonconnectee.domain.TypeAppareil.VENTILATEUR;
import static ma.projet.maisonconnectee.domain.TypeAppareil.VOLET;

import ma.projet.maisonconnectee.domain.capacite.Allumable;

/**
 * Construit une maison de démonstration réaliste, pré-remplie d'appareils (T1.7).
 *
 * <p>Elle sert au démarrage de l'application, aux démonstrations et aux tests : on a tout de
 * suite une maison « vivante » à afficher et à piloter. Tous les appareils sont créés par
 * l'{@link AppareilFactory} (T1.6), et chacun des 17 types est utilisé au moins une fois.
 *
 * <p>Plan : Entrée, Salon, Cuisine, Couloir, Chambre parentale, Chambre enfant, Salle de bain,
 * Bureau. Le couloir contient le capteur de mouvement et la lampe de la règle d'exemple du
 * projet (« mouvement la nuit → allumer la lampe du couloir », phase 6).
 */
public final class MaisonDemo {

    /** Nom de la maison de démonstration. */
    public static final String NOM = "Maison de démonstration";

    private MaisonDemo() {
        // Classe utilitaire : on ne crée pas d'instance.
    }

    /**
     * Crée une nouvelle maison de démonstration. Chaque appel retourne une maison neuve et
     * indépendante (modifier l'une ne change pas les autres).
     *
     * @return la maison, avec ses pièces et ses appareils
     */
    public static Maison creer() {
        AppareilFactory f = new AppareilFactory();
        Maison maison = new Maison(NOM);

        Piece entree = maison.ajouterPiece(new Piece("Entrée"));
        f.creerDans(entree, SERRURE, "Porte d'entrée");
        f.creerDans(entree, CAPTEUR_OUVERTURE, "Ouverture porte d'entrée");
        f.creerDans(entree, CAMERA, "Caméra de l'entrée");
        f.creerDans(entree, ALARME, "Alarme");
        f.creerDans(entree, LAMPE, "Lampe de l'entrée");

        Piece salon = maison.ajouterPiece(new Piece("Salon"));
        f.creerDans(salon, LAMPE_VARIABLE, "Plafonnier du salon");
        f.creerDans(salon, LAMPE, "Lampadaire");
        f.creerDans(salon, THERMOSTAT, "Thermostat du salon");
        f.creerDans(salon, CLIMATISEUR, "Climatiseur du salon");
        f.creerDans(salon, VOLET, "Volet du salon");
        f.creerDans(salon, PRISE, "Prise TV");
        f.creerDans(salon, CAPTEUR_TEMPERATURE, "Température salon");
        f.creerDans(salon, CAPTEUR_LUMINOSITE, "Luminosité salon");

        Piece cuisine = maison.ajouterPiece(new Piece("Cuisine"));
        f.creerDans(cuisine, LAMPE, "Lampe de la cuisine");
        f.creerDans(cuisine, PRISE, "Prise réfrigérateur");
        f.creerDans(cuisine, DETECTEUR_FUMEE, "Détecteur de fumée cuisine");
        f.creerDans(cuisine, CAPTEUR_TEMPERATURE, "Température cuisine");
        f.creerDans(cuisine, CAPTEUR_OUVERTURE, "Fenêtre de la cuisine");

        Piece couloir = maison.ajouterPiece(new Piece("Couloir"));
        f.creerDans(couloir, LAMPE, "Lampe du couloir");
        f.creerDans(couloir, CAPTEUR_MOUVEMENT, "Mouvement couloir");
        f.creerDans(couloir, DETECTEUR_FUMEE, "Détecteur de fumée couloir");

        Piece chambreParentale = maison.ajouterPiece(new Piece("Chambre parentale"));
        f.creerDans(chambreParentale, LAMPE_VARIABLE, "Lampe de chevet");
        f.creerDans(chambreParentale, CHAUFFAGE, "Radiateur chambre parentale");
        f.creerDans(chambreParentale, VOLET, "Volet chambre parentale");
        f.creerDans(chambreParentale, CAPTEUR_TEMPERATURE, "Température chambre parentale");

        Piece chambreEnfant = maison.ajouterPiece(new Piece("Chambre enfant"));
        f.creerDans(chambreEnfant, LAMPE, "Lampe chambre enfant");
        f.creerDans(chambreEnfant, CHAUFFAGE, "Radiateur chambre enfant");
        f.creerDans(chambreEnfant, VOLET, "Volet chambre enfant");
        f.creerDans(chambreEnfant, CAPTEUR_MOUVEMENT, "Mouvement chambre enfant");

        Piece salleDeBain = maison.ajouterPiece(new Piece("Salle de bain"));
        f.creerDans(salleDeBain, LAMPE, "Lampe salle de bain");
        f.creerDans(salleDeBain, CHAUFFAGE, "Sèche-serviettes");
        f.creerDans(salleDeBain, VENTILATEUR, "VMC salle de bain");
        f.creerDans(salleDeBain, CAPTEUR_HUMIDITE, "Humidité salle de bain");

        Piece bureau = maison.ajouterPiece(new Piece("Bureau"));
        f.creerDans(bureau, LAMPE, "Lampe de bureau");
        f.creerDans(bureau, PRISE, "Prise ordinateur");
        f.creerDans(bureau, VENTILATEUR, "Ventilateur du bureau");
        f.creerDans(bureau, CAPTEUR_LUMINOSITE, "Luminosité bureau");

        // Quelques appareils déjà en marche, comme dans une vraie maison :
        // le réfrigérateur est toujours branché, et le thermostat du salon régule.
        allumer(cuisine, "Prise réfrigérateur");
        allumer(salon, "Thermostat du salon");

        return maison;
    }

    // Allume un appareil de la pièce s'il existe et s'il peut être allumé.
    private static void allumer(Piece piece, String nomAppareil) {
        piece.trouverAppareil(nomAppareil)
                .filter(Allumable.class::isInstance)
                .map(Allumable.class::cast)
                .ifPresent(Allumable::allumer);
    }
}
