package ma.projet.maisonconnectee.ia.conseil;

import java.util.List;

import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.Recommandation;

/**
 * Une règle de bon sens qui regarde un profil de consommation et propose des conseils (T8.2).
 *
 * <p>Chaque heuristique est une petite stratégie indépendante (pattern <b>Strategy</b>) : le
 * {@link RecommandeurHeuristique} les applique toutes et rassemble leurs conseils. Pour ajouter
 * un nouveau type de conseil, il suffit d'écrire une nouvelle classe qui implémente cette
 * interface.
 */
@FunctionalInterface
public interface Heuristique {

    /**
     * Applique la règle à un profil.
     *
     * @param profil la photographie de la consommation
     * @return les conseils qui s'appliquent, éventuellement aucun
     */
    List<Recommandation> appliquer(ProfilConsommation profil);
}
