package ma.projet.maisonconnectee.simulation;

/**
 * Un abonné à un type d'événement (T2.2).
 *
 * C'est une interface FONCTIONNELLE (une seule méthode) : on peut donc
 * l'écrire très simplement sous forme de lambda, par exemple :
 *
 *   bus.abonner(TicTacEvenement.class, e -> System.out.println(e.getInstant()));
 *
 * @param <E> le type d'événement écouté
 */
@FunctionalInterface
public interface AbonneEvenement<E extends Evenement> {

    /** Appelée automatiquement quand l'événement écouté est publié. */
    void surEvenement(E evenement);
}
