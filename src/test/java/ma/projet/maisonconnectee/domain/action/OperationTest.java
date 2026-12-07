package ma.projet.maisonconnectee.domain.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.actionneur.Chauffage;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.LampeVariable;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** T10.1 : opérations et actions (patron Commande). */
class OperationTest {

    @Test
    @DisplayName("Une opération ne s'applique qu'aux appareils compatibles")
    void compatibilite() {
        Serrure porte = new Serrure("Porte");
        assertTrue(Operation.VERROUILLER.sAppliqueA(porte));
        assertFalse(Operation.ALLUMER.sAppliqueA(porte));
        assertThrows(IllegalArgumentException.class, () -> Operation.OUVRIR.appliquer(porte));
    }

    @Test
    @DisplayName("Une action sur un appareil l'exécute et vise cet appareil")
    void actionAppareil() {
        Lampe lampe = new Lampe("Lampe");
        ActionAppareil action = new ActionAppareil(lampe, Operation.ALLUMER);
        action.executer();
        assertTrue(lampe.estAllume());
        assertEquals(java.util.Set.of(lampe), action.getAppareilsVises());
        assertTrue(action.decrire().contains("Lampe"));
    }

    @Test
    @DisplayName("Une action de zone touche seulement les appareils des types demandés")
    void actionZone() {
        Maison maison = new Maison("Test");
        Piece salon = maison.ajouterPiece(new Piece("Salon"));
        Lampe lampe = salon.ajouter(new Lampe("Lampe"));
        LampeVariable plafonnier = salon.ajouter(new LampeVariable("Plafonnier"));
        Chauffage radiateur = salon.ajouter(new Chauffage("Radiateur"));
        Volet volet = salon.ajouter(new Volet("Volet"));

        new ActionZone(maison, Operation.ALLUMER, TypeAppareil.LAMPE, TypeAppareil.LAMPE_VARIABLE).executer();
        assertTrue(lampe.estAllume());
        assertTrue(plafonnier.estAllume());
        assertFalse(radiateur.estAllume(), "le radiateur n'est pas une lampe");

        new ActionZone(salon, Operation.FERMER, TypeAppareil.VOLET).executer();
        assertTrue(volet.estFerme());
    }
}
