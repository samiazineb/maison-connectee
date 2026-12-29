package ma.projet.maisonconnectee.export;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ma.projet.maisonconnectee.consommation.Enregistrement;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.TarifHeuresCreuses;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.actionneur.Prise;
import ma.projet.maisonconnectee.i18n.Langue;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.simulation.EventBus;

/** Export CSV : contenu, format Excel (« ; », virgule décimale), échappement et BOM UTF-8. */
class ExportCsvTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 7, 21, 55);

    @AfterEach
    void francais() {
        Messages.utiliser(Langue.FRANCAIS);
    }

    @Test
    @DisplayName("Liste des appareils : en-tête, une ligne par appareil, champs protégés")
    void appareils() {
        Messages.utiliser(Langue.FRANCAIS);
        Piece salon = new Piece("Salon; TV");
        Lampe lampe = salon.ajouter(new Lampe("Lampe \"design\""));
        lampe.allumer();
        Prise prise = salon.ajouter(new Prise("Prise"));
        String[] lignes = ExportCsv.appareils(List.<Appareil>of(lampe, prise)).split("\r\n");

        assertEquals(3, lignes.length);
        assertEquals("N°;Appareil;Pièce;Type;État;Puissance actuelle (W);Énergie consommée (kWh)", lignes[0]);
        assertTrue(lignes[1].startsWith(lampe.getId() + ";\"Lampe \"\"design\"\"\";\"Salon; TV\";Lampe;Allumé;10,0;"),
                lignes[1]);
        assertTrue(lignes[2].contains(";Éteint;"), lignes[2]);
    }

    @Test
    @DisplayName("Consommation : une ligne par créneau et par appareil, avec prix et coût du tarif")
    void consommation() {
        Messages.utiliser(Langue.FRANCAIS);
        Maison maison = new Maison("Test");
        Piece salon = maison.ajouterPiece(new Piece("Salon"));
        Lampe lampe = salon.ajouter(new Lampe("Lampe"));
        HistoriqueConsommation historique = new HistoriqueConsommation(maison, new EventBus(), DEBUT);
        historique.importer(DEBUT, List.of(new Enregistrement(DEBUT, lampe, 0.5),
                new Enregistrement(DEBUT.plusMinutes(5), lampe, 0.25)));
        TarifHeuresCreuses tarif = new TarifHeuresCreuses(1.20, 0.80, java.time.LocalTime.of(22, 0),
                java.time.LocalTime.of(6, 0));

        String[] lignes = ExportCsv.consommation(historique, DEBUT, DEBUT.plusHours(1), tarif).split("\r\n");
        assertEquals(3, lignes.length, Arrays.toString(lignes));
        assertEquals("Date;Heure;Appareil;Pièce;Type;Énergie (kWh);Prix (MAD/kWh);Coût (MAD);Heure creuse", lignes[0]);
        assertEquals("07/12/2026;21:55;Lampe;Salon;Lampe;0,50000;1,20;0,60000;Non", lignes[1]);
        assertEquals("07/12/2026;22:00;Lampe;Salon;Lampe;0,25000;0,80;0,20000;Oui", lignes[2]);
        // En dehors de la période : aucune ligne.
        assertEquals(1, ExportCsv.consommation(historique, DEBUT.plusDays(1), DEBUT.plusDays(2), tarif)
                .split("\r\n").length);
    }

    @Test
    @DisplayName("Le fichier commence par le BOM UTF-8 et garde les accents")
    void fichier(@TempDir Path dossier) throws IOException {
        Path fichier = dossier.resolve("export.csv");
        ExportCsv.ecrire(fichier, "Pièce;Énergie\r\n");
        byte[] octets = Files.readAllBytes(fichier);
        assertArrayEquals(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, Arrays.copyOf(octets, 3));
        assertEquals("\uFEFFPièce;Énergie\r\n", new String(octets, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Échappement RFC 4180")
    void champ() {
        assertEquals("simple", ExportCsv.champ("simple"));
        assertEquals("\"a;b\"", ExportCsv.champ("a;b"));
        assertEquals("\"dit \"\"oui\"\"\"", ExportCsv.champ("dit \"oui\""));
        assertEquals("\"deux\nlignes\"", ExportCsv.champ("deux\nlignes"));
        assertEquals("", ExportCsv.champ(null));
    }
}
