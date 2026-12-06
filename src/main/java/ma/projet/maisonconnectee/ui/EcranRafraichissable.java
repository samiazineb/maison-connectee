package ma.projet.maisonconnectee.ui;

/**
 * Contrôleur d'écran qui sait se remettre à jour à partir de la maison (T3.3).
 *
 * <p>Quand on revient sur un écran, ce qu'il affiche a pu changer entre-temps (un appareil
 * allumé depuis un autre écran, par exemple). Le {@link ControleurPrincipal} appelle donc
 * {@link #rafraichir()} chaque fois qu'il affiche un écran dont le contrôleur implémente cette
 * interface. Il n'a pas besoin de connaître la classe exacte du contrôleur :
 * c'est du <b>polymorphisme</b>.
 */
public interface EcranRafraichissable {

    /** Relit l'état de la maison et met l'écran à jour. */
    void rafraichir();
}
