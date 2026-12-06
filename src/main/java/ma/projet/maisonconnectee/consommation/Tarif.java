package ma.projet.maisonconnectee.consommation;

import java.time.LocalDateTime;

/**
 * Une façon de calculer le prix de l'électricité (T7.4, T7.5).
 *
 * <p>Pattern <b>Strategy</b> : l'historique calcule un coût sans savoir quel tarif est utilisé.
 * Il demande juste « combien coûte un kWh à cet instant ? ». On peut ainsi passer d'un tarif
 * unique à un tarif heures pleines / heures creuses sans changer le calcul.
 */
public interface Tarif {

    /**
     * Retourne le prix d'un kWh consommé à un instant donné.
     *
     * @param instant l'instant de la consommation
     * @return le prix en MAD par kWh
     */
    double prixKwh(LocalDateTime instant);

    /**
     * Indique si un instant est en heures creuses. Par défaut, il n'y a pas d'heures creuses.
     *
     * @param instant l'instant à tester
     * @return {@code true} en heures creuses
     */
    default boolean estHeureCreuse(LocalDateTime instant) {
        return false;
    }

    /**
     * Retourne le nom court du tarif, affiché dans la liste de choix.
     *
     * @return par exemple « Tarif unique »
     */
    String getNom();

    /**
     * Décrit les prix du tarif.
     *
     * @return par exemple « 1.20 MAD/kWh »
     */
    String decrire();
}
