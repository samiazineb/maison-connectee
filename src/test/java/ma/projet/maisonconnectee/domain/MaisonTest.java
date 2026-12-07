package ma.projet.maisonconnectee.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import ma.projet.maisonconnectee.domain.actionneur.Chauffage;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capteur.Capteur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** T10.1 : la maison (patron Composite) et la fabrique d'appareils. */
class MaisonTest {

    private Maison maison;
    private Piece salon;
    private Piece cuisine;
    private Lampe lampe;
    private Chauffage chauffage;

    @BeforeEach
    void preparer() {
        maison = new Maison("Test");
        salon = maison.ajouterPiece(new Piece("Salon"));
        cuisine = maison.ajouterPiece(new Piece("Cuisine"));
        lampe = salon.ajouter(new Lampe("Lampe du salon"));
        chauffage = cuisine.ajouter(new Chauffage("Radiateur"));
    }

    @Test
    @DisplayName("La puissance de la maison est la somme de celle de ses pièces (Composite)")
    void puissanceTotale() {
        lampe.allumer();
        chauffage.allumer();
        assertEquals(lampe.getPuissanceActuelle(), salon.getPuissanceActuelle(), 1e-9);
        assertEquals(lampe.getPuissanceActuelle() + chauffage.getPuissanceActuelle(),
                maison.getPuissanceActuelle(), 1e-9);
    }

    @Test
    @DisplayName("Deux pièces ne peuvent pas avoir le même nom")
    void pieceEnDouble() {
        assertThrows(IllegalArgumentException.class, () -> maison.ajouterPiece(new Piece("Salon")));
    }

    @Test
    @DisplayName("Déplacer un appareil le retire de son ancienne pièce")
    void deplacerAppareil() {
        cuisine.ajouter(lampe);
        assertFalse(salon.getAppareils().contains(lampe));
        assertTrue(cuisine.getAppareils().contains(lampe));
        assertSame(cuisine, lampe.getPiece().orElseThrow());
    }

    @Test
    @DisplayName("On retrouve les appareils par type, par nom et par identifiant")
    void recherches() {
        assertEquals(List.of(lampe), salon.getAppareils(Lampe.class));
        assertEquals(2, maison.getAppareils(Allumable.class).size());
        assertSame(lampe, salon.trouverAppareil("lampe du salon").orElseThrow());
        assertSame(chauffage, maison.trouverAppareil(chauffage.getId()).orElseThrow());
        assertTrue(maison.trouverPiece("Garage").isEmpty());
    }

    @Test
    @DisplayName("Retirer un appareil le détache de toute pièce")
    void retirer() {
        assertTrue(salon.retirer(lampe));
        assertTrue(lampe.getPiece().isEmpty());
        assertFalse(salon.retirer(lampe));
    }

    @ParameterizedTest(name = "la fabrique crée un appareil de type {0}")
    @EnumSource(TypeAppareil.class)
    void fabrique(TypeAppareil type) {
        Appareil appareil = new AppareilFactory().creerDans(salon, type, "Appareil " + type);
        assertEquals(type, appareil.getType());
        assertEquals("Appareil " + type, appareil.getNom());
        assertEquals(type.estCapteur(), appareil instanceof Capteur);
        assertSame(salon, appareil.getPiece().orElseThrow());
    }

    @Test
    @DisplayName("La maison de démonstration : 8 pièces, 37 appareils, seuls le frigo et le thermostat tournent")
    void maisonDemo() {
        Maison demo = MaisonDemo.creer();
        assertEquals(8, demo.getPieces().size());
        assertEquals(37, demo.getAppareils().size());
        List<String> allumes = demo.getAppareils().stream()
                .filter(a -> !(a instanceof Capteur) && a.getEtat() == EtatAppareil.ALLUME)
                .map(Appareil::getNom).sorted().toList();
        assertEquals(List.of("Prise réfrigérateur", "Thermostat du salon"), allumes);
    }
}
