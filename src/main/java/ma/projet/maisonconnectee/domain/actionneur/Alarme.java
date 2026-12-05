package ma.projet.maisonconnectee.domain.actionneur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Alarme / sirène (T1.3).
 *
 * <p>« Allumer » l'alarme signifie l'<b>armer</b> : elle surveille. Elle ne sonne que si on la
 * {@linkplain #declencher() déclenche} alors qu'elle est armée (par exemple quand une règle
 * détecte une intrusion, en phase 6). La désarmer arrête aussi la sirène.
 */
public class Alarme extends Actionneur {

    private boolean declenchee;

    /**
     * Crée une alarme désarmée.
     *
     * @param nom   nom affiché
     * @param piece nom de la pièce
     */
    public Alarme(String nom, String piece) {
        super(nom, piece, TypeAppareil.ALARME.getPuissanceParDefaut());
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.ALARME;
    }

    /**
     * Fait sonner la sirène, uniquement si l'alarme est armée.
     *
     * @return {@code true} si la sirène sonne, {@code false} si l'alarme était désarmée
     */
    public boolean declencher() {
        if (estAllume()) {
            declenchee = true;
        }
        return declenchee;
    }

    /** Arrête la sirène ; l'alarme reste armée. */
    public void arreterSirene() {
        declenchee = false;
    }

    /**
     * Indique si la sirène sonne.
     *
     * @return {@code true} si l'alarme est déclenchée
     */
    public boolean estDeclenchee() {
        return declenchee;
    }

    /** Désarme l'alarme, ce qui arrête aussi la sirène. */
    @Override
    public void eteindre() {
        super.eteindre();
        declenchee = false;
    }

    @Override
    protected String details() {
        if (declenchee) {
            return "SIRÈNE EN COURS";
        }
        return estAllume() ? "armée" : "désarmée";
    }
}
