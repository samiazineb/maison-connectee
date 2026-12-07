package ma.projet.maisonconnectee.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ma.projet.maisonconnectee.domain.actionneur.Chauffage;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.LampeVariable;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** T10.1 : comportement des appareils (états, puissance, bornes). */
class AppareilTest {

    @Test
    @DisplayName("Une lampe neuve est éteinte et ne consomme rien")
    void lampeNeuveEteinte() {
        Lampe lampe = new Lampe("Lampe");
        assertFalse(lampe.estAllume());
        assertEquals(EtatAppareil.ETEINT, lampe.getEtat());
        assertEquals(0, lampe.getPuissanceActuelle());
    }

    @Test
    @DisplayName("Allumer puis éteindre une lampe change son état et sa puissance")
    void allumerEteindre() {
        Lampe lampe = new Lampe("Lampe");
        lampe.allumer();
        assertTrue(lampe.estAllume());
        assertEquals(lampe.getPuissanceNominale(), lampe.getPuissanceActuelle());
        lampe.eteindre();
        assertFalse(lampe.estAllume());
        assertEquals(0, lampe.getPuissanceActuelle());
    }

    @Test
    @DisplayName("La puissance d'une lampe à variateur suit son intensité")
    void lampeVariable() {
        LampeVariable lampe = new LampeVariable("Plafonnier");
        lampe.allumer();
        lampe.setNiveau(50);
        assertEquals(lampe.getPuissanceNominale() / 2, lampe.getPuissanceActuelle(), 1e-9);
    }

    @ParameterizedTest(name = "niveau {0} refusé")
    @ValueSource(ints = {-1, 101, 1000})
    void niveauHorsBornesRefuse(int niveau) {
        LampeVariable lampe = new LampeVariable("Plafonnier");
        assertThrows(IllegalArgumentException.class, () -> lampe.setNiveau(niveau));
    }

    @Test
    @DisplayName("La consigne d'un chauffage doit rester entre ses bornes")
    void consigneChauffage() {
        Chauffage chauffage = new Chauffage("Radiateur");
        chauffage.setValeurCible(22);
        assertEquals(22, chauffage.getValeurCible());
        assertThrows(IllegalArgumentException.class, () -> chauffage.setValeurCible(chauffage.getValeurMax() + 1));
        assertThrows(IllegalArgumentException.class, () -> chauffage.setValeurCible(chauffage.getValeurMin() - 1));
        assertEquals(22, chauffage.getValeurCible(), "une consigne refusée ne change rien");
    }

    @Test
    @DisplayName("Un volet s'ouvre et se ferme complètement")
    void volet() {
        Volet volet = new Volet("Volet");
        volet.ouvrir();
        assertEquals(100, volet.getNiveau());
        assertFalse(volet.estFerme());
        volet.fermer();
        assertTrue(volet.estFerme());
    }

    @Test
    @DisplayName("Une serrure se verrouille et se déverrouille")
    void serrure() {
        Serrure serrure = new Serrure("Porte");
        serrure.verrouiller();
        assertTrue(serrure.estVerrouillee());
        serrure.deverrouiller();
        assertFalse(serrure.estVerrouillee());
    }

    @Test
    @DisplayName("Un capteur refuse une mesure impossible")
    void capteurBorne() {
        CapteurTemperature capteur = new CapteurTemperature("Température");
        capteur.setMesure(25.0);
        assertEquals(25.0, capteur.getMesure());
        assertThrows(IllegalArgumentException.class, () -> capteur.setMesure(capteur.getValeurMax() + 1));
        assertThrows(IllegalArgumentException.class, () -> capteur.setMesure(Double.NaN));
    }

    @Test
    @DisplayName("Le compteur d'énergie s'additionne et refuse une valeur négative")
    void energie() {
        Lampe lampe = new Lampe("Lampe");
        lampe.ajouterEnergie(0.5);
        lampe.ajouterEnergie(0.25);
        assertEquals(0.75, lampe.getEnergieConsommee(), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> lampe.ajouterEnergie(-1));
    }

    @Test
    @DisplayName("Deux appareils de même nom restent distincts (identifiant unique)")
    void identifiantUnique() {
        Lampe a = new Lampe("Lampe");
        Lampe b = new Lampe("Lampe");
        assertTrue(a.getId() != b.getId());
        assertFalse(a.equals(b));
    }
}
