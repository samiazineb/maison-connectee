package ma.projet.maisonconnectee.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.service.FiltreAppareils.Etat;

/** Recherche et filtres combinables des appareils. */
class FiltreAppareilsTest {

    private Maison maison;

    @BeforeEach
    void preparer() {
        maison = MaisonDemo.creer();
    }

    private List<String> noms(FiltreAppareils filtre) {
        return filtre.appliquer(maison).stream().map(Appareil::getNom).toList();
    }

    @Test
    @DisplayName("Sans critère, tout passe")
    void aucunFiltre() {
        assertEquals(maison.getAppareils().size(), FiltreAppareils.AUCUN.appliquer(maison).size());
        assertFalse(FiltreAppareils.AUCUN.estActif());
        assertFalse(new FiltreAppareils("  ", null, null, null).estActif());
    }

    @Test
    @DisplayName("Le texte ignore majuscules et accents, et cherche aussi dans la pièce et le type")
    void texte() {
        assertEquals(List.of("Caméra de l'entrée"), noms(new FiltreAppareils("CAMERA", null, null, Etat.TOUS)));
        // « entree » (sans accent) trouve les 5 appareils de la pièce « Entrée ».
        assertEquals(5, noms(new FiltreAppareils("entree", null, null, Etat.TOUS)).size());
        // Le type : « volet roulant » est le libellé du type VOLET.
        assertEquals(3, noms(new FiltreAppareils("volet roulant", null, null, Etat.TOUS)).size());
        assertTrue(noms(new FiltreAppareils("introuvable", null, null, Etat.TOUS)).isEmpty());
    }

    @Test
    @DisplayName("Les critères se combinent : pièce + type + état")
    void combinaison() {
        Piece salon = maison.trouverPiece("Salon").orElseThrow();
        assertEquals(8, noms(new FiltreAppareils(null, salon, null, Etat.TOUS)).size());
        assertEquals(List.of("Lampadaire"), noms(new FiltreAppareils(null, salon, TypeAppareil.LAMPE, Etat.TOUS)));

        assertTrue(noms(new FiltreAppareils("lamp", null, TypeAppareil.LAMPE, Etat.ALLUMES)).isEmpty());
        maison.getAppareils(Lampe.class).stream().filter(l -> l.getNom().equals("Lampadaire")).forEach(Lampe::allumer);
        assertEquals(List.of("Lampadaire"), noms(new FiltreAppareils("lamp", null, TypeAppareil.LAMPE, Etat.ALLUMES)));
        assertFalse(noms(new FiltreAppareils("lamp", null, TypeAppareil.LAMPE, Etat.ETEINTS)).contains("Lampadaire"));
        assertTrue(new FiltreAppareils(null, null, null, Etat.ETEINTS).estActif());
    }
}
