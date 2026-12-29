package ma.projet.maisonconnectee.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ma.projet.maisonconnectee.consommation.Enregistrement;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.persistance.ConvertisseurEtat;
import ma.projet.maisonconnectee.persistance.DepotBaseDeDonnees;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde;
import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.regle.MoteurRegles;
import ma.projet.maisonconnectee.regle.ReglesDemo;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.securite.AccesRefuseException;
import ma.projet.maisonconnectee.securite.Role;
import ma.projet.maisonconnectee.securite.Utilisateur;
import ma.projet.maisonconnectee.simulation.EventBus;

/**
 * CRUD des pièces et des appareils, règles de gestion et contrôle d'accès de
 * {@link ServiceAdministration}, sur la maison de démonstration.
 */
class ServiceAdministrationTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 7, 8, 0);
    private static final Utilisateur ADMIN = new Utilisateur(1, "admin", "Admin", Role.ADMINISTRATEUR, true, null);
    private static final Utilisateur HABITANT = new Utilisateur(2, "habitant", "Habitant", Role.HABITANT, true, null);

    private Maison maison;
    private GestionnaireScenarios scenarios;
    private MoteurRegles regles;
    private HistoriqueConsommation historique;
    private Utilisateur connecte;
    private ServiceAdministration service;

    @BeforeEach
    void preparer() {
        maison = MaisonDemo.creer();
        EventBus bus = new EventBus();
        scenarios = new GestionnaireScenarios(bus);
        ScenariosDemo.creer(maison).forEach(scenarios::ajouter);
        regles = new MoteurRegles(bus);
        ReglesDemo.creer(maison).forEach(regles::ajouter);
        historique = new HistoriqueConsommation(maison, bus, DEBUT);
        connecte = ADMIN;
        service = new ServiceAdministration(maison, scenarios, regles, historique, () -> connecte);
    }

    private Appareil appareil(String nom) {
        return maison.getAppareils().stream().filter(a -> a.getNom().equals(nom)).findFirst().orElseThrow();
    }

    private Piece piece(String nom) {
        return maison.trouverPiece(nom).orElseThrow();
    }

    @Test
    @DisplayName("CRUD des pièces : créer, renommer, supprimer")
    void crudPieces() {
        int avant = maison.getPieces().size();
        Piece buanderie = service.creerPiece("  Buanderie ");
        assertEquals("Buanderie", buanderie.getNom());
        assertEquals(avant + 1, maison.getPieces().size());

        service.renommerPiece(buanderie, "Cellier");
        assertTrue(maison.trouverPiece("Cellier").isPresent());
        service.renommerPiece(buanderie, "cellier"); // même pièce : changer la casse est permis

        service.supprimerPiece(buanderie);
        assertEquals(avant, maison.getPieces().size());
    }

    @Test
    @DisplayName("Pièces : nom obligatoire et unique ; une pièce non vide n'est pas supprimée")
    void reglesPieces() {
        assertThrows(IllegalArgumentException.class, () -> service.creerPiece(" "));
        assertThrows(IllegalArgumentException.class, () -> service.creerPiece("salon"));
        Piece bureau = piece("Bureau");
        assertThrows(IllegalArgumentException.class, () -> service.renommerPiece(bureau, "Cuisine"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.supprimerPiece(bureau));
        assertTrue(e.getMessage().contains("Bureau"), e.getMessage());
        assertTrue(maison.trouverPiece("Bureau").isPresent());
    }

    @Test
    @DisplayName("CRUD des appareils : créer, modifier (nom et pièce), supprimer")
    void crudAppareils() {
        int avant = maison.getAppareils().size();
        Piece bureau = piece("Bureau");
        Appareil lampe = service.creerAppareil(bureau, TypeAppareil.LAMPE_VARIABLE, "Lampe d'appoint");
        assertEquals(avant + 1, maison.getAppareils().size());
        assertEquals(bureau, lampe.getPiece().orElseThrow());
        assertEquals(TypeAppareil.LAMPE_VARIABLE, lampe.getType());

        Piece salon = piece("Salon");
        service.modifierAppareil(lampe, "Lampe de lecture", salon);
        assertEquals("Lampe de lecture", lampe.getNom());
        assertEquals(salon, lampe.getPiece().orElseThrow());
        assertFalse(bureau.getAppareils().contains(lampe));

        service.supprimerAppareil(lampe);
        assertEquals(avant, maison.getAppareils().size());
        assertTrue(lampe.getPiece().isEmpty());
    }

    @Test
    @DisplayName("Appareils : nom unique dans la maison, pièce et type obligatoires")
    void reglesAppareils() {
        Piece bureau = piece("Bureau");
        assertThrows(IllegalArgumentException.class, () -> service.creerAppareil(bureau, TypeAppareil.LAMPE, "lampadaire"));
        assertThrows(IllegalArgumentException.class, () -> service.creerAppareil(null, TypeAppareil.LAMPE, "X"));
        assertThrows(IllegalArgumentException.class, () -> service.creerAppareil(bureau, null, "X"));
        assertThrows(IllegalArgumentException.class, () -> service.creerAppareil(bureau, TypeAppareil.LAMPE, ""));
        assertThrows(IllegalArgumentException.class,
                () -> service.modifierAppareil(appareil("Lampe de bureau"), "Alarme", bureau));
    }

    @Test
    @DisplayName("Un appareil utilisé par un scénario ou une règle n'est pas supprimé")
    void appareilUtilise() {
        // Dans un scénario (« Prise TV ») et dans une condition OU d'une règle (détecteur de fumée).
        for (String nom : List.of("Prise TV", "Mouvement couloir", "Lampe du couloir", "Détecteur de fumée cuisine")) {
            Appareil a = appareil(nom);
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> service.supprimerAppareil(a), nom);
            assertTrue(e.getMessage().contains(nom), e.getMessage());
            assertTrue(a.getPiece().isPresent(), nom + " est toujours installé");
        }
        assertFalse(service.utilisateursDe(appareil("Prise TV")).isEmpty());
        assertTrue(service.utilisateursDe(appareil("Prise ordinateur")).isEmpty());
    }

    @Test
    @DisplayName("Contrôle d'accès côté service : l'habitant ne peut rien administrer")
    void habitantRefuse() {
        connecte = HABITANT;
        Piece bureau = piece("Bureau");
        Appareil prise = appareil("Prise ordinateur");
        assertThrows(AccesRefuseException.class, () -> service.creerPiece("Garage"));
        assertThrows(AccesRefuseException.class, () -> service.renommerPiece(bureau, "Studio"));
        assertThrows(AccesRefuseException.class, () -> service.supprimerPiece(bureau));
        assertThrows(AccesRefuseException.class, () -> service.creerAppareil(bureau, TypeAppareil.LAMPE, "L"));
        assertThrows(AccesRefuseException.class, () -> service.modifierAppareil(prise, "P", bureau));
        assertThrows(AccesRefuseException.class, () -> service.supprimerAppareil(prise));
        connecte = null;
        assertThrows(AccesRefuseException.class, () -> service.creerPiece("Garage"));
        assertTrue(maison.trouverPiece("Garage").isEmpty());
        assertTrue(prise.getPiece().isPresent());
    }

    @Test
    @DisplayName("Supprimer un appareil efface son historique, et la maison s'enregistre encore en base")
    void suppressionEtSauvegarde() {
        Appareil prise = appareil("Prise ordinateur");
        Appareil lampe = appareil("Lampe de bureau");
        historique.importer(DEBUT, List.of(new Enregistrement(DEBUT, prise, 0.5), new Enregistrement(DEBUT, lampe, 0.2)));

        service.supprimerAppareil(prise);
        assertTrue(historique.tousLesEnregistrements().stream().noneMatch(e -> e.appareil() == prise));
        assertEquals(1, historique.tousLesEnregistrements().size());

        // Avant la correction, la clé étrangère releve_consommation → appareil faisait échouer la sauvegarde.
        DepotBaseDeDonnees depot = new DepotBaseDeDonnees(BaseDeDonnees.enMemoire("admin_sauvegarde"));
        EtatSauvegarde etat = ConvertisseurEtat.capturer(maison, scenarios.getScenarios(), regles.getRegles(),
                historique, DEBUT.plusHours(1), new EtatSauvegarde.Preferences("SOMBRE", "fr", null, 60, null));
        depot.sauvegarder(etat);
        ConvertisseurEtat.Restauration relue = ConvertisseurEtat.restaurer(depot.charger().orElseThrow());
        assertEquals(maison.getAppareils().size(), relue.maison().getAppareils().size());
        assertTrue(relue.avertissements().isEmpty(), relue.avertissements().toString());
    }
}
