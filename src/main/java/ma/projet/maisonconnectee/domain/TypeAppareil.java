package ma.projet.maisonconnectee.domain;

/**
 * Tous les types d'appareils que la maison sait gérer (T1.2).
 *
 * <p>En Java, une {@code enum} est une vraie classe : chaque constante est un objet qui
 * peut porter des attributs. Ici, chaque type connaît son libellé lisible, sa catégorie
 * (actionneur ou capteur) et sa puissance électrique par défaut. La fabrique
 * {@code AppareilFactory} (T1.6) s'en servira pour créer les appareils.
 */
public enum TypeAppareil {

    // ----- Actionneurs : ils agissent sur la maison -----
    LAMPE("Lampe", Categorie.ACTIONNEUR, 10),
    LAMPE_VARIABLE("Lampe à variateur", Categorie.ACTIONNEUR, 12),
    THERMOSTAT("Thermostat", Categorie.ACTIONNEUR, 3),
    CLIMATISEUR("Climatiseur", Categorie.ACTIONNEUR, 1500),
    CHAUFFAGE("Chauffage", Categorie.ACTIONNEUR, 2000),
    VOLET("Volet roulant", Categorie.ACTIONNEUR, 150),
    PRISE("Prise connectée", Categorie.ACTIONNEUR, 1),
    SERRURE("Serrure connectée", Categorie.ACTIONNEUR, 5),
    CAMERA("Caméra", Categorie.ACTIONNEUR, 8),
    VENTILATEUR("Ventilateur", Categorie.ACTIONNEUR, 50),
    ALARME("Alarme", Categorie.ACTIONNEUR, 15),

    // ----- Capteurs : ils mesurent ce qui se passe -----
    CAPTEUR_TEMPERATURE("Capteur de température", Categorie.CAPTEUR, 0.5),
    CAPTEUR_HUMIDITE("Capteur d'humidité", Categorie.CAPTEUR, 0.5),
    CAPTEUR_LUMINOSITE("Capteur de luminosité", Categorie.CAPTEUR, 0.5),
    CAPTEUR_MOUVEMENT("Capteur de mouvement", Categorie.CAPTEUR, 1),
    CAPTEUR_OUVERTURE("Capteur d'ouverture", Categorie.CAPTEUR, 0.5),
    DETECTEUR_FUMEE("Détecteur de fumée", Categorie.CAPTEUR, 1);

    /** Les deux grandes familles d'appareils. */
    public enum Categorie {
        /** Appareil qui agit (allume, chauffe, ferme...). */
        ACTIONNEUR,
        /** Appareil qui mesure (température, mouvement...). */
        CAPTEUR
    }

    private final String libelle;
    private final Categorie categorie;
    private final double puissanceParDefaut;

    // Le constructeur d'une enum est toujours privé : seules les constantes ci-dessus existent.
    TypeAppareil(String libelle, Categorie categorie, double puissanceParDefaut) {
        this.libelle = libelle;
        this.categorie = categorie;
        this.puissanceParDefaut = puissanceParDefaut;
    }

    /**
     * Retourne le nom lisible du type.
     *
     * @return par exemple {@code "Lampe à variateur"}
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * Retourne la famille du type.
     *
     * @return {@link Categorie#ACTIONNEUR} ou {@link Categorie#CAPTEUR}
     */
    public Categorie getCategorie() {
        return categorie;
    }

    /**
     * Indique si ce type est un capteur.
     *
     * @return {@code true} pour un capteur, {@code false} pour un actionneur
     */
    public boolean estCapteur() {
        return categorie == Categorie.CAPTEUR;
    }

    /**
     * Retourne la puissance habituelle de ce type d'appareil.
     *
     * @return la puissance en watts
     */
    public double getPuissanceParDefaut() {
        return puissanceParDefaut;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
