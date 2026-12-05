package ma.projet.maisonconnectee.domain;

import java.util.Objects;

import ma.projet.maisonconnectee.domain.capacite.Consommateur;

/**
 * Classe mère de tous les appareils de la maison (T1.2).
 *
 * <p>Elle est <b>abstraite</b> : on ne crée jamais un « appareil » tout court, mais toujours
 * une {@code Lampe}, un {@code Thermostat}, un capteur... (classes filles, T1.3 et T1.4).
 * Elle regroupe ce que tous les appareils ont en commun : un identifiant, un nom, une pièce,
 * une puissance et un état.
 *
 * <p><b>Encapsulation :</b> tous les attributs sont {@code private}. L'état ne peut être
 * modifié que par les classes filles, via {@link #setEtat(EtatAppareil)} qui est
 * {@code protected} : un code extérieur ne peut pas mettre un appareil dans un état
 * incohérent, il doit passer par les méthodes prévues (par exemple {@code allumer()}).
 *
 * <p>Tout appareil consomme de l'électricité, d'où l'implémentation de {@link Consommateur}.
 */
public abstract class Appareil implements Consommateur {

    // Compteur partagé par TOUS les appareils (static) : sert à donner un id unique à chacun.
    private static int compteur = 0;

    private final int id;
    private String nom;
    private String piece;
    private final double puissanceNominale;
    private EtatAppareil etat;
    private double energieConsommee; // en kWh, alimentée par la simulation (T2.5)

    /**
     * Crée un appareil, éteint et sans consommation au départ.
     *
     * @param nom               nom affiché, par exemple {@code "Lampe du salon"}
     * @param piece             nom de la pièce où se trouve l'appareil
     * @param puissanceNominale puissance en watts quand l'appareil fonctionne
     * @throws IllegalArgumentException si le nom est vide ou la puissance négative
     * @throws NullPointerException     si le nom ou la pièce est {@code null}
     */
    protected Appareil(String nom, String piece, double puissanceNominale) {
        if (puissanceNominale < 0) {
            throw new IllegalArgumentException("La puissance ne peut pas être négative : " + puissanceNominale);
        }
        setNom(nom);
        setPiece(piece);
        // L'id n'est attribué qu'une fois les vérifications passées : pas de numéro "perdu".
        this.id = ++compteur;
        this.puissanceNominale = puissanceNominale;
        this.etat = EtatAppareil.ETEINT;
        this.energieConsommee = 0;
    }

    /**
     * Retourne le type précis de l'appareil.
     *
     * <p>Méthode <b>abstraite</b> : chaque classe fille est obligée de l'écrire. Par exemple,
     * {@code Lampe} retournera {@link TypeAppareil#LAMPE}.
     *
     * @return le type de l'appareil
     */
    public abstract TypeAppareil getType();

    /**
     * Donne des détails propres à chaque type d'appareil, ajoutés à la fin de {@link #toString()}.
     * Par défaut il n'y en a pas ; une classe fille peut redéfinir cette méthode
     * (par exemple un thermostat ajoutera {@code "consigne 21.0 °C"}).
     *
     * @return un texte court, ou une chaîne vide
     */
    protected String details() {
        return "";
    }

    // ----- Accesseurs (getters / setters) -----

    /**
     * Retourne l'identifiant unique de l'appareil, attribué automatiquement à la création.
     *
     * @return un entier strictement positif
     */
    public int getId() {
        return id;
    }

    /**
     * Retourne le nom de l'appareil.
     *
     * @return le nom affiché
     */
    public String getNom() {
        return nom;
    }

    /**
     * Renomme l'appareil.
     *
     * @param nom nouveau nom, non vide
     * @throws IllegalArgumentException si le nom est vide
     * @throws NullPointerException     si le nom est {@code null}
     */
    public void setNom(String nom) {
        Objects.requireNonNull(nom, "Le nom est obligatoire");
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom ne peut pas être vide");
        }
        this.nom = nom.strip();
    }

    /**
     * Retourne la pièce de l'appareil.
     *
     * @return le nom de la pièce
     */
    public String getPiece() {
        return piece;
    }

    /**
     * Déplace l'appareil dans une autre pièce.
     *
     * @param piece nom de la nouvelle pièce
     * @throws NullPointerException si la pièce est {@code null}
     */
    public void setPiece(String piece) {
        this.piece = Objects.requireNonNull(piece, "La pièce est obligatoire");
    }

    /**
     * Retourne l'état actuel de l'appareil.
     *
     * @return {@link EtatAppareil#ALLUME} ou {@link EtatAppareil#ETEINT}
     */
    public EtatAppareil getEtat() {
        return etat;
    }

    /**
     * Change l'état de l'appareil. Réservé aux classes filles ({@code protected}).
     *
     * @param etat le nouvel état
     * @throws NullPointerException si l'état est {@code null}
     */
    protected void setEtat(EtatAppareil etat) {
        this.etat = Objects.requireNonNull(etat, "L'état est obligatoire");
    }

    // ----- Consommation (interface Consommateur) -----

    @Override
    public double getPuissanceNominale() {
        return puissanceNominale;
    }

    @Override
    public double getPuissanceActuelle() {
        return etat == EtatAppareil.ALLUME ? puissanceNominale : 0;
    }

    @Override
    public double getEnergieConsommee() {
        return energieConsommee;
    }

    // ----- Méthodes héritées de Object -----

    /**
     * Description lisible, par exemple :
     * {@code #3 Lampe "Lampe du salon" [Salon] allumé, 10 W}.
     */
    @Override
    public String toString() {
        String texte = String.format("#%d %s \"%s\" [%s] %s, %s W",
                id, getType().getLibelle(), nom, piece, etat, formaterPuissance(puissanceNominale));
        String details = details();
        return details.isEmpty() ? texte : texte + ", " + details;
    }

    /** Deux appareils sont égaux s'ils ont le même identifiant. */
    @Override
    public boolean equals(Object autre) {
        if (this == autre) {
            return true;
        }
        if (!(autre instanceof Appareil appareil)) {
            return false;
        }
        return id == appareil.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    // Affiche "10" plutôt que "10.0", mais garde "0.5".
    private static String formaterPuissance(double watts) {
        return watts == Math.rint(watts) ? String.valueOf((long) watts) : String.valueOf(watts);
    }
}
