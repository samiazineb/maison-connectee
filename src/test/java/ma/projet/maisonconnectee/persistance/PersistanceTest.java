package ma.projet.maisonconnectee.persistance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.MaisonDemo;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.LampeVariable;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.ReglesDemo;
import ma.projet.maisonconnectee.scenario.Scenario;
import ma.projet.maisonconnectee.scenario.ScenariosDemo;
import ma.projet.maisonconnectee.simulation.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * T11.1 : sauvegarde et rechargement de tout l'état de la maison (patron Dépôt).
 *
 * <p>Chaque test écrit un vrai fichier JSON dans un dossier temporaire, le relit avec un
 * nouveau dépôt (comme au redémarrage de l'application) et compare la maison reconstruite
 * à l'originale.
 */
class PersistanceTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 7, 7, 0);
    private static final EtatSauvegarde.Preferences PREFERENCES =
            new EtatSauvegarde.Preferences("CLAIR", "ar", "Heures pleines / creuses", 600, "LOCAL");

    @TempDir
    Path dossier;

    private Maison maison;
    private List<Scenario> scenarios;
    private List<Regle> regles;
    private HistoriqueConsommation historique;

    @BeforeEach
    void preparer() {
        maison = MaisonDemo.creer();
        scenarios = ScenariosDemo.creer(maison);
        regles = ReglesDemo.creer(maison);
        historique = new HistoriqueConsommation(maison, new EventBus(), DEBUT);
        // Quelques changements par rapport à la maison de démonstration
        maison.getAppareils(Lampe.class).get(0).allumer();
        LampeVariable variable = maison.getAppareils(LampeVariable.class).get(0);
        variable.allumer();
        variable.setNiveau(35);
        maison.getAppareils(Serrure.class).forEach(Serrure::deverrouiller);
        regles.get(0).setActive(false);
        regles.get(1).restaurerStatistiques(3, DEBUT.plusHours(2));
        // Trois heures de consommation, une mesure toutes les 5 minutes
        for (int minutes = 5; minutes <= 180; minutes += 5) {
            maison.getAppareils(Lampe.class).get(0).ajouterEnergie(0.005);
            historique.enregistrer(DEBUT.plusMinutes(minutes));
        }
    }

    private EtatSauvegarde capturer() {
        return ConvertisseurEtat.capturer(maison, scenarios, regles, historique, DEBUT.plusHours(3), PREFERENCES);
    }

    // Sauvegarde dans un fichier, puis relit avec un nouveau dépôt, comme au redémarrage.
    private ConvertisseurEtat.Restauration allerRetour() {
        Path fichier = dossier.resolve("sauvegarde.json");
        new DepotJson(fichier).sauvegarder(capturer());
        EtatSauvegarde relu = new DepotJson(fichier).charger().orElseThrow();
        return ConvertisseurEtat.restaurer(relu);
    }

    private static Map<String, Appareil> parNom(Maison m) {
        return m.getAppareils().stream().collect(Collectors.toMap(Appareil::getNom, Function.identity()));
    }

    @Test
    @DisplayName("Les pièces et les appareils retrouvent leur état exact")
    void appareils() {
        ConvertisseurEtat.Restauration r = allerRetour();
        assertTrue(r.avertissements().isEmpty(), () -> "avertissements : " + r.avertissements());
        assertEquals(maison.getPieces().size(), r.maison().getPieces().size());
        Map<String, Appareil> avant = parNom(maison);
        Map<String, Appareil> apres = parNom(r.maison());
        assertEquals(avant.keySet(), apres.keySet());
        avant.forEach((nom, appareil) -> {
            Appareil relu = apres.get(nom);
            assertEquals(appareil.getClass(), relu.getClass(), nom);
            assertEquals(appareil.getEtat(), relu.getEtat(), nom);
            assertEquals(appareil.getDetails(), relu.getDetails(), nom);
            assertEquals(appareil.getEnergieConsommee(), relu.getEnergieConsommee(), 1e-9, nom);
        });
        LampeVariable variable = r.maison().getAppareils(LampeVariable.class).get(0);
        assertEquals(35, variable.getNiveau());
        assertTrue(r.maison().getAppareils(Serrure.class).stream().noneMatch(Serrure::estVerrouillee));
    }

    @Test
    @DisplayName("Les scénarios et les règles sont reconstruits à l'identique")
    void scenariosEtRegles() {
        ConvertisseurEtat.Restauration r = allerRetour();
        assertEquals(scenarios.stream().map(Scenario::decrire).toList(),
                r.scenarios().stream().map(Scenario::decrire).toList());
        assertEquals(regles.stream().map(Regle::decrire).toList(), r.regles().stream().map(Regle::decrire).toList());
        assertEquals(regles.stream().map(Regle::isActive).toList(), r.regles().stream().map(Regle::isActive).toList());
        assertEquals(regles.stream().map(Regle::getPriorite).toList(),
                r.regles().stream().map(Regle::getPriorite).toList());
        Regle stats = r.regles().get(1);
        assertEquals(3, stats.getNombreDeclenchements());
        assertEquals(DEBUT.plusHours(2), stats.getDernierDeclenchement().orElseThrow());
    }

    @Test
    @DisplayName("Les actions d'un scénario rechargé visent les nouveaux appareils")
    void actionsReliees() {
        ConvertisseurEtat.Restauration r = allerRetour();
        Map<String, Appareil> apres = parNom(r.maison());
        for (Scenario scenario : r.scenarios()) {
            for (Appareil vise : scenario.getAppareilsVises()) {
                assertTrue(apres.get(vise.getNom()) == vise, "même objet que dans la maison rechargée : " + vise);
            }
        }
    }

    @Test
    @DisplayName("L'historique de consommation et les préférences sont conservés")
    void historiqueEtPreferences() {
        ConvertisseurEtat.Restauration r = allerRetour();
        HistoriqueConsommation relu = new HistoriqueConsommation(r.maison(), new EventBus(), r.instant());
        relu.importer(r.origineHistorique(), r.historique());
        assertEquals(historique.nombreCreneaux(), relu.nombreCreneaux());
        assertEquals(historique.energie(DEBUT, DEBUT.plusHours(3)), relu.energie(DEBUT, DEBUT.plusHours(3)), 1e-9);
        assertTrue(relu.energie(DEBUT, DEBUT.plusHours(3)) > 0);
        assertEquals(DEBUT.plusHours(3), r.instant());
        assertEquals(PREFERENCES, r.preferences());
    }

    @Test
    @DisplayName("Pas de fichier : rien à recharger")
    void sansFichier() {
        assertTrue(new DepotJson(dossier.resolve("absent.json")).charger().isEmpty());
    }

    @Test
    @DisplayName("Un fichier abîmé est signalé et mis de côté, sans être perdu")
    void fichierAbime() throws Exception {
        Path fichier = dossier.resolve("sauvegarde.json");
        Files.writeString(fichier, "{ \"version\": 1, \"pieces\": [ ", StandardCharsets.UTF_8);
        DepotJson depot = new DepotJson(fichier);
        assertThrows(PersistanceException.class, depot::charger);
        assertTrue(Files.exists(dossier.resolve("sauvegarde.json.illisible")), "copie gardée");
    }

    @Test
    @DisplayName("Une version future du format est refusée")
    void versionInconnue() throws Exception {
        Path fichier = dossier.resolve("sauvegarde.json");
        Files.writeString(fichier, "{ \"version\": 99 }", StandardCharsets.UTF_8);
        assertThrows(PersistanceException.class, new DepotJson(fichier)::charger);
    }

    @Test
    @DisplayName("Effacer supprime le fichier ; l'écriture ne laisse pas de fichier temporaire")
    void effacer() {
        Path fichier = dossier.resolve("sous-dossier/sauvegarde.json");
        DepotJson depot = new DepotJson(fichier);
        depot.sauvegarder(capturer());
        assertTrue(Files.exists(fichier), "le dossier parent est créé au besoin");
        assertFalse(Files.exists(fichier.resolveSibling("sauvegarde.json.tmp")));
        depot.effacer();
        assertTrue(depot.charger().isEmpty());
    }

    @Test
    @DisplayName("Une action qui vise un appareil disparu donne un avertissement, pas un échec")
    void toleranceAuxErreurs() {
        EtatSauvegarde etat = capturer();
        int valide = etat.pieces().stream().flatMap(p -> p.appareils().stream())
                .filter(a -> a.type() == TypeAppareil.LAMPE).findFirst().orElseThrow().ref();
        EtatSauvegarde.ScenarioSauve abime = new EtatSauvegarde.ScenarioSauve("Scénario abîmé", List.of(
                new ActionSauvee.SurAppareil(999, Operation.ALLUMER),
                new ActionSauvee.SurAppareil(valide, Operation.ALLUMER)), null, null);
        List<EtatSauvegarde.ScenarioSauve> liste = new ArrayList<>(etat.scenarios());
        liste.add(abime);
        EtatSauvegarde modifie = new EtatSauvegarde(etat.version(), etat.enregistreLe(), etat.instant(),
                etat.preferences(), etat.nomMaison(), etat.pieces(), liste, etat.regles(),
                etat.origineHistorique(), etat.historique());

        ConvertisseurEtat.Restauration r = ConvertisseurEtat.restaurer(modifie);
        assertFalse(r.avertissements().isEmpty(), "l'action impossible est signalée");
        assertEquals(maison.getAppareils().size(), r.maison().getAppareils().size(), "la maison est intacte");
        assertTrue(r.scenarios().stream().anyMatch(s -> s.getNom().equals("Scénario abîmé")
                && s.getActions().size() == 1), "l'action valide est gardée");
    }

    @Test
    @DisplayName("Le dépôt en mémoire garde le dernier état (utile pour les tests)")
    void depotMemoire() {
        DepotMemoire depot = new DepotMemoire();
        assertTrue(depot.charger().isEmpty());
        depot.sauvegarder(capturer());
        depot.sauvegarder(capturer());
        assertEquals(2, depot.getNombreSauvegardes());
        assertEquals(PREFERENCES, depot.charger().orElseThrow().preferences());
        depot.effacer();
        assertTrue(depot.charger().isEmpty());
    }
}
