package ma.projet.maisonconnectee.securite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;

/**
 * Authentification, rôles et CRUD des comptes, sur une base H2 en mémoire.
 */
class ServiceUtilisateursTest {

    private BaseDeDonnees base;
    private ServiceUtilisateurs service;
    private Utilisateur admin;

    @BeforeEach
    void preparer(TestInfo info) {
        base = BaseDeDonnees.enMemoire("comptes_" + info.getTestMethod().orElseThrow().getName());
        service = new ServiceUtilisateurs(base);
        service.initialiser();
        admin = service.connecter(ServiceUtilisateurs.ADMIN_IDENTIFIANT, ServiceUtilisateurs.ADMIN_MOT_DE_PASSE);
    }

    private Utilisateur habitant() {
        return service.connecter(ServiceUtilisateurs.HABITANT_IDENTIFIANT, ServiceUtilisateurs.HABITANT_MOT_DE_PASSE);
    }

    private List<String> colonne(String sql) throws SQLException {
        try (Connection c = base.ouvrir(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            List<String> valeurs = new ArrayList<>();
            while (r.next()) {
                valeurs.add(r.getString(1));
            }
            return valeurs;
        }
    }

    // ----- Hachage -----

    @Test
    @DisplayName("PBKDF2 : l'empreinte n'est pas le mot de passe, le sel change à chaque fois")
    void hachage() {
        String a = HacheurMotDePasse.hacher("Secret123");
        String b = HacheurMotDePasse.hacher("Secret123");
        assertTrue(a.startsWith("PBKDF2$"));
        assertFalse(a.contains("Secret123"));
        assertNotEquals(a, b, "deux sels différents donnent deux empreintes différentes");
        assertTrue(HacheurMotDePasse.verifier("Secret123", a));
        assertTrue(HacheurMotDePasse.verifier("Secret123", b));
        assertFalse(HacheurMotDePasse.verifier("secret123", a));
        assertFalse(HacheurMotDePasse.verifier("Secret123", "n'importe quoi"));
        assertFalse(HacheurMotDePasse.verifier(null, a));
    }

    // ----- Connexion -----

    @Test
    @DisplayName("Premier lancement : les 2 rôles et les 2 comptes de test sont créés, une seule fois")
    void comptesDeTest() throws SQLException {
        assertEquals(List.of("ADMINISTRATEUR", "HABITANT"), colonne("SELECT code FROM role ORDER BY code"));
        service.initialiser(); // un second lancement ne recrée rien
        assertEquals(List.of("admin", "habitant"), colonne("SELECT identifiant FROM utilisateur ORDER BY identifiant"));
        assertEquals(Role.ADMINISTRATEUR, admin.role());
        assertEquals(Role.HABITANT, habitant().role());
        assertNotNull(admin.derniereConnexion());
    }

    @Test
    @DisplayName("Aucun mot de passe en clair dans la base")
    void pasDeMotDePasseEnClair() throws SQLException {
        for (String empreinte : colonne("SELECT mot_de_passe FROM utilisateur")) {
            assertTrue(empreinte.startsWith("PBKDF2$"), empreinte);
            assertFalse(empreinte.contains(ServiceUtilisateurs.ADMIN_MOT_DE_PASSE));
            assertFalse(empreinte.contains(ServiceUtilisateurs.HABITANT_MOT_DE_PASSE));
        }
    }

    @Test
    @DisplayName("On ne peut pas entrer sans compte valide")
    void connexionRefusee() {
        assertThrows(AuthentificationException.class, () -> service.connecter("admin", "mauvais"));
        assertThrows(AuthentificationException.class, () -> service.connecter("inconnu", "Admin2026"));
        assertThrows(AuthentificationException.class, () -> service.connecter("", ""));
        assertThrows(AuthentificationException.class, () -> service.connecter(null, null));
        // L'identifiant ne tient pas compte des majuscules ; le mot de passe, si.
        assertEquals("admin", service.connecter("ADMIN", "Admin2026").identifiant());
        assertThrows(AuthentificationException.class, () -> service.connecter("admin", "admin2026"));
    }

    @Test
    @DisplayName("5 échecs de suite bloquent le compte ; l'administrateur le débloque")
    void blocageApresCinqEchecs() {
        for (int i = 1; i < ServiceUtilisateurs.ECHECS_MAX; i++) {
            AuthentificationException e = assertThrows(AuthentificationException.class,
                    () -> service.connecter("habitant", "faux"));
            assertTrue(e.getMessage().contains(String.valueOf(ServiceUtilisateurs.ECHECS_MAX - i)), e.getMessage());
        }
        assertThrows(AuthentificationException.class, () -> service.connecter("habitant", "faux"));
        // Bloqué : même le bon mot de passe est refusé.
        assertThrows(AuthentificationException.class, this::habitant);

        Utilisateur bloque = service.lister(admin).stream().filter(u -> u.identifiant().equals("habitant"))
                .findFirst().orElseThrow();
        assertFalse(bloque.actif());
        service.modifier(admin, bloque.id(), bloque.nomComplet(), bloque.role(), true, null);
        assertEquals("habitant", habitant().identifiant(), "réactivé, il peut se reconnecter");
    }

    @Test
    @DisplayName("Une connexion réussie remet le compteur d'échecs à zéro")
    void reussiteRemetAZero() {
        for (int i = 0; i < ServiceUtilisateurs.ECHECS_MAX - 1; i++) {
            assertThrows(AuthentificationException.class, () -> service.connecter("habitant", "faux"));
        }
        habitant();
        for (int i = 0; i < ServiceUtilisateurs.ECHECS_MAX - 1; i++) {
            assertThrows(AuthentificationException.class, () -> service.connecter("habitant", "faux"));
        }
        assertEquals("habitant", habitant().identifiant(), "toujours pas bloqué");
    }

    // ----- Rôles et contrôle d'accès -----

    @Test
    @DisplayName("Les droits de chaque rôle")
    void droitsDesRoles() {
        for (Permission p : Permission.values()) {
            assertTrue(Role.ADMINISTRATEUR.peut(p), p.name());
        }
        Utilisateur habitant = habitant();
        assertTrue(habitant.peut(Permission.PILOTER));
        assertTrue(habitant.peut(Permission.CREER));
        assertFalse(habitant.peut(Permission.SUPPRIMER));
        assertFalse(habitant.peut(Permission.ADMINISTRER));
        assertFalse(habitant.peut(Permission.REINITIALISER));
        Utilisateur desactive = new Utilisateur(1, "x", "X", Role.ADMINISTRATEUR, false, null);
        assertFalse(desactive.peut(Permission.PILOTER), "un compte désactivé n'a aucun droit");
    }

    @Test
    @DisplayName("Le refus est vérifié côté service : un habitant ne gère pas les comptes")
    void habitantRefuse() {
        Utilisateur habitant = habitant();
        assertThrows(AccesRefuseException.class, () -> service.lister(habitant));
        assertThrows(AccesRefuseException.class, () -> service.creer(habitant, "pirate", "Pirate", Role.ADMINISTRATEUR,
                "Motdepasse1"));
        assertThrows(AccesRefuseException.class, () -> service.supprimer(habitant, admin.id()));
        assertThrows(AccesRefuseException.class, () -> service.lister(null));
    }

    // ----- CRUD des comptes -----

    @Test
    @DisplayName("CRUD : créer, lister, modifier, supprimer un compte")
    void crud() {
        Utilisateur cree = service.creer(admin, "samia", "Samia Zineb", Role.HABITANT, "Maison2026");
        assertEquals(3, service.lister(admin).size());
        assertEquals("samia", service.connecter("samia", "Maison2026").identifiant());

        Utilisateur modifie = service.modifier(admin, cree.id(), "Samia Z.", Role.ADMINISTRATEUR, true, "Nouveau2026");
        assertEquals("Samia Z.", modifie.nomComplet());
        assertEquals(Role.ADMINISTRATEUR, modifie.role());
        assertThrows(AuthentificationException.class, () -> service.connecter("samia", "Maison2026"));
        assertEquals(Role.ADMINISTRATEUR, service.connecter("samia", "Nouveau2026").role());

        // Sans nouveau mot de passe, l'ancien est gardé.
        service.modifier(admin, cree.id(), "Samia", Role.HABITANT, true, "");
        assertEquals("Samia", service.connecter("samia", "Nouveau2026").nomComplet());

        service.supprimer(admin, cree.id());
        assertEquals(2, service.lister(admin).size());
        assertThrows(AuthentificationException.class, () -> service.connecter("samia", "Nouveau2026"));
    }

    @Test
    @DisplayName("Validation : identifiant unique et valide, mot de passe assez fort, nom obligatoire")
    void validation() {
        assertThrows(IllegalArgumentException.class,
                () -> service.creer(admin, "Admin", "Doublon", Role.HABITANT, "Motdepasse1"));
        assertThrows(IllegalArgumentException.class,
                () -> service.creer(admin, "a b", "Espace", Role.HABITANT, "Motdepasse1"));
        assertThrows(IllegalArgumentException.class,
                () -> service.creer(admin, "court", "Court", Role.HABITANT, "abc1"));
        assertThrows(IllegalArgumentException.class,
                () -> service.creer(admin, "lettres", "Lettres", Role.HABITANT, "seulementdeslettres"));
        assertThrows(IllegalArgumentException.class,
                () -> service.creer(admin, "chiffres", "Chiffres", Role.HABITANT, "1234567890"));
        assertThrows(IllegalArgumentException.class,
                () -> service.creer(admin, "sansnom", " ", Role.HABITANT, "Motdepasse1"));
        assertEquals(2, service.lister(admin).size(), "aucun compte invalide n'a été créé");
    }

    @Test
    @DisplayName("Il reste toujours un administrateur actif, et on ne se supprime pas soi-même")
    void dernierAdministrateur() {
        assertThrows(IllegalArgumentException.class, () -> service.supprimer(admin, admin.id()));
        assertThrows(IllegalArgumentException.class,
                () -> service.modifier(admin, admin.id(), "Admin", Role.HABITANT, true, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.modifier(admin, admin.id(), "Admin", Role.ADMINISTRATEUR, false, null));

        // Avec un second administrateur, le premier peut être rétrogradé.
        Utilisateur second = service.creer(admin, "admin2", "Admin 2", Role.ADMINISTRATEUR, "Second2026");
        service.modifier(second, admin.id(), "Admin", Role.HABITANT, true, null);
        assertEquals(Role.HABITANT, service.connecter("admin", "Admin2026").role());
        // Et maintenant c'est « admin2 » le dernier : il ne peut pas être supprimé par « admin ».
        Utilisateur ancienAdmin = service.connecter("admin", "Admin2026");
        assertThrows(AccesRefuseException.class, () -> service.supprimer(ancienAdmin, second.id()));
    }

    @Test
    @DisplayName("Le script sql/donnees-demo.sql contient les 2 comptes de test, hachés, qui se connectent")
    void comptesDuScriptDeDemonstration() throws Exception {
        BaseDeDonnees demo = BaseDeDonnees.enMemoire("comptes_script_demo");
        demo.executerScript(java.nio.file.Files.readString(java.nio.file.Path.of("sql", "donnees-demo.sql")));
        ServiceUtilisateurs comptes = new ServiceUtilisateurs(demo);
        comptes.initialiser(); // ne recrée rien : les comptes existent déjà
        Utilisateur a = comptes.connecter("admin", ServiceUtilisateurs.ADMIN_MOT_DE_PASSE);
        assertEquals(Role.ADMINISTRATEUR, a.role());
        assertEquals(Role.HABITANT, comptes.connecter("habitant", ServiceUtilisateurs.HABITANT_MOT_DE_PASSE).role());
        // La numérotation automatique continue après les comptes du script.
        comptes.creer(a, "nouveau", "Nouveau", Role.HABITANT, "Nouveau2026");
        assertEquals(3, comptes.lister(a).size());
    }
}
