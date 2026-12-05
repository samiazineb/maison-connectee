package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.capacite.Allumable;

/**
 * Classe mère des actionneurs qui s'allument et s'éteignent (T1.3).
 *
 * <p>Elle écrit <b>une seule fois</b> {@code allumer()}, {@code eteindre()} et
 * {@code estAllume()} pour toutes ses classes filles (Lampe, Prise, Thermostat...),
 * au lieu de répéter ce code dans chacune : c'est l'intérêt de l'<b>héritage</b>.
 * Elle reste abstraite car {@code getType()} n'est toujours pas défini.
 */
public abstract class Actionneur extends Appareil implements Allumable {

    /**
     * Crée un actionneur éteint.
     *
     * @param nom               nom affiché
     * @param piece             nom de la pièce
     * @param puissanceNominale puissance en watts quand il fonctionne
     */
    protected Actionneur(String nom, String piece, double puissanceNominale) {
        super(nom, piece, puissanceNominale);
    }

    @Override
    public void allumer() {
        setEtat(EtatAppareil.ALLUME);
    }

    @Override
    public void eteindre() {
        setEtat(EtatAppareil.ETEINT);
    }

    @Override
    public boolean estAllume() {
        return getEtat() == EtatAppareil.ALLUME;
    }
}
