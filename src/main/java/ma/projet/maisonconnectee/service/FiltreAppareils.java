package ma.projet.maisonconnectee.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Allumable;

/**
 * Recherche et filtres des appareils : par texte, par pièce, par type et par état.
 *
 * <p>Tous les critères sont facultatifs ({@code null} ou vide = pas de filtre) et se
 * <b>combinent</b> : « lampe » + pièce « Salon » + « allumés » donne les lampes allumées du
 * salon. La recherche de texte ignore les majuscules et les accents (« eclairage » trouve
 * « Éclairage ») et porte sur le nom de l'appareil, celui de sa pièce et son type.
 *
 * @param texte le texte recherché, ou {@code null}
 * @param piece la pièce, ou {@code null} pour toutes
 * @param type  le type d'appareil, ou {@code null} pour tous
 * @param etat  allumés, éteints ou tous ({@code null} = tous)
 */
public record FiltreAppareils(String texte, Piece piece, TypeAppareil type, Etat etat) implements Predicate<Appareil> {

    /** Le filtre sur l'état de marche. */
    public enum Etat {
        /** Tous les appareils. */
        TOUS,
        /** Seulement les appareils allumés. */
        ALLUMES,
        /** Seulement les appareils éteints (ou qui ne s'allument pas). */
        ETEINTS
    }

    /** Un filtre qui laisse tout passer. */
    public static final FiltreAppareils AUCUN = new FiltreAppareils(null, null, null, Etat.TOUS);

    @Override
    public boolean test(Appareil appareil) {
        if (piece != null && appareil.getPiece().orElse(null) != piece) {
            return false;
        }
        if (type != null && appareil.getType() != type) {
            return false;
        }
        boolean allume = appareil instanceof Allumable a && a.estAllume();
        if (etat == Etat.ALLUMES && !allume || etat == Etat.ETEINTS && allume) {
            return false;
        }
        if (texte == null || texte.isBlank()) {
            return true;
        }
        String cherche = simplifier(texte);
        return simplifier(appareil.getNom()).contains(cherche)
                || simplifier(appareil.getPiece().map(Piece::getNom).orElse("")).contains(cherche)
                || simplifier(appareil.getType().getLibelle()).contains(cherche);
    }

    /**
     * Applique le filtre à tous les appareils d'une maison.
     *
     * @param maison la maison
     * @return les appareils retenus, pièce par pièce
     */
    public List<Appareil> appliquer(Maison maison) {
        return maison.getAppareils().stream().filter(this).toList();
    }

    /**
     * Indique si le filtre restreint quelque chose.
     *
     * @return {@code false} si tous les critères sont vides
     */
    public boolean estActif() {
        return texte != null && !texte.isBlank() || piece != null || type != null || etat != null && etat != Etat.TOUS;
    }

    // Minuscules, sans accents : « Éclairage » devient « eclairage ».
    static String simplifier(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).strip();
    }
}
