package ma.projet.maisonconnectee.domain;

import java.util.List;
import java.util.Optional;

/**
 * La maison : le sommet de l'arbre {@code Maison → Pièce → Appareil} (T1.5).
 *
 * <p>Grâce au pattern <b>Composite</b>, elle sait donner sa puissance totale, son énergie
 * totale ou la liste de tous ses appareils, simplement en le demandant à chacune de ses
 * pièces (voir {@link Conteneur}).
 */
public class Maison extends Conteneur<Piece> {

    /**
     * Crée une maison sans pièce.
     *
     * @param nom nom de la maison, par exemple {@code "Ma maison"}
     */
    public Maison(String nom) {
        super(nom);
    }

    /**
     * Ajoute une pièce à la maison.
     *
     * @param piece la pièce à ajouter
     * @return la pièce elle-même, pour pouvoir écrire
     *         {@code Piece salon = maison.ajouterPiece(new Piece("Salon"));}
     * @throws IllegalArgumentException si une pièce porte déjà ce nom
     */
    public Piece ajouterPiece(Piece piece) {
        if (trouverPiece(piece.getNom()).isPresent()) {
            throw new IllegalArgumentException("Une pièce s'appelle déjà « " + piece.getNom() + " »");
        }
        ajouterElement(piece);
        return piece;
    }

    /**
     * Retire une pièce (et donc tous ses appareils) de la maison.
     *
     * @param piece la pièce à retirer
     * @return {@code true} si elle était dans la maison
     */
    public boolean retirerPiece(Piece piece) {
        return retirerElement(piece);
    }

    /**
     * Retourne les pièces de la maison, dans l'ordre où elles ont été ajoutées.
     *
     * @return une liste non modifiable
     */
    public List<Piece> getPieces() {
        return getElements();
    }

    /**
     * Cherche une pièce par son nom (sans tenir compte des majuscules).
     *
     * @param nom le nom recherché
     * @return la pièce si elle existe, sinon {@link Optional#empty()}
     */
    public Optional<Piece> trouverPiece(String nom) {
        return getElements().stream()
                .filter(p -> p.getNom().equalsIgnoreCase(nom))
                .findFirst();
    }

    /**
     * Cherche un appareil par son identifiant, dans toutes les pièces.
     *
     * @param id l'identifiant de l'appareil
     * @return l'appareil s'il existe, sinon {@link Optional#empty()}
     */
    public Optional<Appareil> trouverAppareil(int id) {
        return getAppareils().stream()
                .filter(a -> a.getId() == id)
                .findFirst();
    }

    /**
     * Décrit toute la maison, pièce par pièce, sur plusieurs lignes.
     *
     * @return un texte lisible, pratique pour les tests et le débogage
     */
    public String decrire() {
        StringBuilder texte = new StringBuilder(getNom()).append('\n');
        for (Piece piece : getPieces()) {
            texte.append("  ").append(piece).append('\n');
            for (Appareil appareil : piece.getAppareils()) {
                texte.append("    ").append(appareil).append('\n');
            }
        }
        return texte.toString();
    }

    @Override
    public String toString() {
        return getNom() + " (" + getPieces().size() + " pièce(s), " + getAppareils().size() + " appareil(s))";
    }
}
