package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Serrure connectée d'une porte (T1.3).
 *
 * <p>Comme le {@link Volet}, elle ne s'allume pas : elle se verrouille. Elle hérite donc
 * directement d'{@link Appareil}, sans la capacité {@code Allumable}. Sa consommation au repos
 * est négligeable : elle reste dans l'état « éteint ».
 */
public class Serrure extends Appareil {

    private boolean verrouillee = true;

    /**
     * Crée une serrure verrouillée (par sécurité).
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Serrure(String nom, String piece) {
        super(nom, piece, TypeAppareil.SERRURE.getPuissanceParDefaut());
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.SERRURE;
    }

    /** Verrouille la porte. */
    public void verrouiller() {
        verrouillee = true;
    }

    /** Déverrouille la porte. */
    public void deverrouiller() {
        verrouillee = false;
    }

    /**
     * Indique si la porte est verrouillée.
     *
     * @return {@code true} si verrouillée
     */
    public boolean estVerrouillee() {
        return verrouillee;
    }

    @Override
    protected String details() {
        return verrouillee ? "verrouillée" : "déverrouillée";
    }
}
