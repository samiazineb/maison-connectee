package ma.projet.maisonconnectee.domain.capteur;

/**
 * Capteur qui répond par oui ou non (T1.4) : mouvement détecté, porte ouverte, fumée détectée.
 *
 * <p>Il fixe le paramètre générique de {@link Capteur} à {@code Boolean}. Chaque classe fille
 * donne le texte à afficher pour « oui » et pour « non ».
 */
public abstract class CapteurBinaire extends Capteur<Boolean> {

    private final String texteVrai;
    private final String texteFaux;

    /**
     * Crée un capteur binaire dont la mesure de départ est « non » ({@code false}).
     *
     * @param nom               nom affiché
     * @param piece             nom de la pièce
     * @param puissanceNominale puissance en watts
     * @param texteVrai         texte affiché quand la mesure vaut {@code true}
     * @param texteFaux         texte affiché quand la mesure vaut {@code false}
     */
    protected CapteurBinaire(String nom, String piece, double puissanceNominale,
                             String texteVrai, String texteFaux) {
        super(nom, piece, puissanceNominale);
        this.texteVrai = texteVrai;
        this.texteFaux = texteFaux;
        setMesure(false);
    }

    /** Un capteur binaire n'a pas d'unité. */
    @Override
    public String getUnite() {
        return "";
    }

    @Override
    protected String details() {
        return getMesure() ? texteVrai : texteFaux;
    }
}
