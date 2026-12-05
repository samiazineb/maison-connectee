package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Lampe simple : allumée ou éteinte (T1.3).
 */
public class Lampe extends Actionneur {

    /**
     * Crée une lampe éteinte, avec la puissance par défaut d'une lampe.
     *
     * @param nom   nom affiché, par exemple {@code "Lampe du salon"}
     */
    public Lampe(String nom) {
        this(nom, TypeAppareil.LAMPE.getPuissanceParDefaut());
    }

    /**
     * Constructeur réservé aux classes filles, qui ont leur propre puissance par défaut.
     *
     * @param nom               nom affiché
     * @param puissanceNominale puissance en watts
     */
    protected Lampe(String nom, double puissanceNominale) {
        super(nom, puissanceNominale);
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.LAMPE;
    }
}
