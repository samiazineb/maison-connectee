package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.capacite.Reglable;

/**
 * Classe mère des actionneurs qui ont une consigne de température :
 * {@link Thermostat}, {@link Climatiseur} et {@link Chauffage} (T1.3).
 *
 * <p>Les bornes changent d'un appareil à l'autre (un climatiseur ne descend pas sous 16 °C),
 * donc chaque classe fille les donne à son constructeur ; la vérification, elle, est écrite
 * une seule fois ici.
 */
public abstract class ActionneurReglable extends Actionneur implements Reglable {

    private final double valeurMin;
    private final double valeurMax;
    private double valeurCible;

    /**
     * Crée un actionneur réglable, éteint, avec une consigne initiale.
     *
     * @param nom               nom affiché
     * @param piece             nom de la pièce
     * @param puissanceNominale puissance en watts quand il fonctionne
     * @param valeurMin         consigne minimale autorisée, en °C
     * @param valeurMax         consigne maximale autorisée, en °C
     * @param valeurInitiale    consigne de départ, en °C
     * @throws IllegalArgumentException si les bornes sont incohérentes ou la consigne hors bornes
     */
    protected ActionneurReglable(String nom, String piece, double puissanceNominale,
                                 double valeurMin, double valeurMax, double valeurInitiale) {
        super(nom, piece, puissanceNominale);
        if (valeurMin > valeurMax) {
            throw new IllegalArgumentException("Bornes incohérentes : " + valeurMin + " > " + valeurMax);
        }
        this.valeurMin = valeurMin;
        this.valeurMax = valeurMax;
        setValeurCible(valeurInitiale);
    }

    @Override
    public double getValeurCible() {
        return valeurCible;
    }

    @Override
    public void setValeurCible(double valeur) {
        if (valeur < valeurMin || valeur > valeurMax) {
            throw new IllegalArgumentException(
                    "La consigne doit être entre " + valeurMin + " et " + valeurMax + " " + getUnite() + " : " + valeur);
        }
        this.valeurCible = valeur;
    }

    @Override
    public double getValeurMin() {
        return valeurMin;
    }

    @Override
    public double getValeurMax() {
        return valeurMax;
    }

    @Override
    public String getUnite() {
        return "°C";
    }

    @Override
    protected String details() {
        return "consigne " + valeurCible + " " + getUnite();
    }
}
