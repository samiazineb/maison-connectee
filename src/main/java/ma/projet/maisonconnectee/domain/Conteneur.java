package ma.projet.maisonconnectee.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Élément qui en contient d'autres : c'est le « composite » du pattern <b>Composite</b> (T1.5).
 *
 * <p>Ses totaux (puissance, énergie) sont simplement la <b>somme</b> de ceux de ses
 * éléments, quels qu'ils soient. Une {@link Piece} est un {@code Conteneur<Appareil>}, une
 * {@link Maison} est un {@code Conteneur<Piece>} : le même code sert aux deux niveaux.
 *
 * <p>La liste des éléments est <b>encapsulée</b> : on ne peut la lire qu'en version non
 * modifiable ; pour ajouter ou retirer, il faut passer par les méthodes des classes filles,
 * qui gardent la cohérence (par exemple, un appareil ne peut pas être dans deux pièces).
 *
 * @param <E> le type des éléments contenus
 */
public abstract class Conteneur<E extends ElementMaison> implements ElementMaison {

    private String nom;
    private final List<E> elements = new ArrayList<>();

    /**
     * Crée un conteneur vide.
     *
     * @param nom nom du conteneur, non vide
     */
    protected Conteneur(String nom) {
        setNom(nom);
    }

    @Override
    public String getNom() {
        return nom;
    }

    /**
     * Renomme le conteneur.
     *
     * @param nom nouveau nom, non vide
     * @throws IllegalArgumentException si le nom est vide
     * @throws NullPointerException     si le nom est {@code null}
     */
    public void setNom(String nom) {
        Objects.requireNonNull(nom, "Le nom est obligatoire");
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom ne peut pas être vide");
        }
        this.nom = nom.strip();
    }

    /**
     * Retourne les éléments directement contenus (sans descendre plus bas).
     *
     * @return une vue non modifiable des éléments
     */
    protected List<E> getElements() {
        return Collections.unmodifiableList(elements);
    }

    /**
     * Ajoute un élément à la fin de la liste. Réservé aux classes filles.
     *
     * @param element l'élément à ajouter
     */
    protected void ajouterElement(E element) {
        elements.add(Objects.requireNonNull(element));
    }

    /**
     * Retire un élément. Réservé aux classes filles.
     *
     * @param element l'élément à retirer
     * @return {@code true} s'il était présent
     */
    protected boolean retirerElement(E element) {
        return elements.remove(element);
    }

    // ----- Composite : on délègue aux éléments et on additionne -----

    @Override
    public List<Appareil> getAppareils() {
        List<Appareil> resultat = new ArrayList<>();
        for (E element : elements) {
            resultat.addAll(element.getAppareils()); // appel polymorphe : pièce ou appareil
        }
        return Collections.unmodifiableList(resultat);
    }

    @Override
    public double getPuissanceNominale() {
        return elements.stream().mapToDouble(ElementMaison::getPuissanceNominale).sum();
    }

    @Override
    public double getPuissanceActuelle() {
        return elements.stream().mapToDouble(ElementMaison::getPuissanceActuelle).sum();
    }

    @Override
    public double getEnergieConsommee() {
        return elements.stream().mapToDouble(ElementMaison::getEnergieConsommee).sum();
    }
}
