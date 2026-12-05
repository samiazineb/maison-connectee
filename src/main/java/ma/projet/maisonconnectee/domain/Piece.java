package ma.projet.maisonconnectee.domain;

import java.util.List;
import java.util.Optional;

/**
 * Pièce de la maison (salon, chambre...) : elle contient des appareils (T1.5).
 *
 * <p>Le lien est tenu <b>dans les deux sens</b> : la pièce connaît ses appareils, et chaque
 * appareil connaît sa pièce ({@link Appareil#getPiece()}). Seule la pièce peut modifier ce
 * lien, ce qui garantit qu'il reste cohérent : ajouter un appareil à une pièce le retire
 * automatiquement de son ancienne pièce.
 */
public class Piece extends Conteneur<Appareil> {

    /**
     * Crée une pièce vide.
     *
     * @param nom nom de la pièce, par exemple {@code "Salon"}
     */
    public Piece(String nom) {
        super(nom);
    }

    /**
     * Installe un appareil dans cette pièce. S'il était dans une autre pièce, il en est retiré.
     *
     * @param appareil l'appareil à installer
     * @return l'appareil lui-même, pour pouvoir écrire
     *         {@code Lampe l = salon.ajouter(new Lampe("Plafonnier"));}
     * @param <A> le type exact de l'appareil
     */
    public <A extends Appareil> A ajouter(A appareil) {
        if (appareil.getPiece().orElse(null) == this) {
            return appareil;
        }
        appareil.getPiece().ifPresent(ancienne -> ancienne.retirer(appareil));
        ajouterElement(appareil);
        appareil.setPiece(this);
        return appareil;
    }

    /**
     * Retire un appareil de cette pièce ; il n'est alors plus dans aucune pièce.
     *
     * @param appareil l'appareil à retirer
     * @return {@code true} s'il était dans cette pièce
     */
    public boolean retirer(Appareil appareil) {
        boolean retire = retirerElement(appareil);
        if (retire) {
            appareil.setPiece(null);
        }
        return retire;
    }

    /**
     * Cherche un appareil de la pièce par son nom (sans tenir compte des majuscules).
     *
     * @param nom le nom recherché
     * @return l'appareil s'il existe, sinon {@link Optional#empty()}
     */
    public Optional<Appareil> trouverAppareil(String nom) {
        return getElements().stream()
                .filter(a -> a.getNom().equalsIgnoreCase(nom))
                .findFirst();
    }

    /**
     * Retourne les appareils de la pièce.
     *
     * @return une liste non modifiable
     */
    @Override
    public List<Appareil> getAppareils() {
        return getElements();
    }

    @Override
    public String toString() {
        return getNom() + " (" + getElements().size() + " appareil(s))";
    }
}
