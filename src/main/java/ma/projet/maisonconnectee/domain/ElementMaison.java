package ma.projet.maisonconnectee.domain;

import java.util.List;

import ma.projet.maisonconnectee.domain.capacite.Consommateur;

/**
 * Élément de la maison : un appareil, une pièce ou la maison entière (T1.5).
 *
 * <p>C'est le « composant » du pattern <b>Composite</b>. Il permet de traiter de la même
 * façon un élément simple (un {@link Appareil}, la « feuille ») et un groupe d'éléments
 * (une {@link Piece} ou la {@link Maison}, les « composites »). Par exemple,
 * {@code getPuissanceActuelle()} donne la puissance d'une lampe, d'une pièce ou de toute la
 * maison : le code appelant n'a pas besoin de savoir à quoi il parle.
 */
public interface ElementMaison extends Consommateur {

    /**
     * Retourne le nom de l'élément.
     *
     * @return par exemple {@code "Lampe du salon"}, {@code "Salon"} ou {@code "Ma maison"}
     */
    String getNom();

    /**
     * Retourne tous les appareils contenus dans cet élément, à tous les niveaux.
     * Pour un appareil seul, la liste ne contient que lui-même.
     *
     * @return une liste non modifiable
     */
    List<Appareil> getAppareils();

    /**
     * Retourne les appareils de cet élément qui ont une certaine capacité ou une certaine classe.
     *
     * <p>Exemple : {@code maison.getAppareils(Allumable.class).forEach(Allumable::eteindre)}
     * éteint tout ce qui peut l'être dans la maison (<b>polymorphisme</b>). Méthode
     * <b>générique</b> : le type de la liste retournée dépend de la classe demandée.
     *
     * @param <T>   le type recherché
     * @param genre la classe ou l'interface recherchée, par exemple {@code Allumable.class}
     * @return une liste non modifiable des appareils de ce type
     */
    default <T> List<T> getAppareils(Class<T> genre) {
        return getAppareils().stream()
                .filter(genre::isInstance)
                .map(genre::cast)
                .toList();
    }
}
