package ma.projet.maisonconnectee.export;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import ma.projet.maisonconnectee.consommation.Enregistrement;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.i18n.Messages;

/**
 * Export au format CSV, lisible directement par Excel (ou LibreOffice) :
 * <ul>
 *   <li>séparateur « ; » et virgule décimale, comme l'attend un Excel français ;</li>
 *   <li>encodage UTF-8 précédé d'un <b>BOM</b> : sans lui, Excel afficherait mal les accents ;</li>
 *   <li>un champ qui contient « ; », des guillemets ou un retour à la ligne est mis entre
 *       guillemets (et ses guillemets sont doublés), selon la norme RFC 4180.</li>
 * </ul>
 * Les méthodes {@code consommation} et {@code appareils} produisent le texte (facile à tester) ;
 * {@link #ecrire(Path, String)} l'enregistre dans un fichier.
 */
public final class ExportCsv {

    /** Séparateur de colonnes. */
    public static final char SEPARATEUR = ';';
    /** Marque d'ordre des octets (BOM) UTF-8, pour qu'Excel reconnaisse l'encodage. */
    public static final String BOM = "\uFEFF";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final String FIN_LIGNE = "\r\n";

    private ExportCsv() {
        // Classe utilitaire.
    }

    /**
     * Exporte l'historique de consommation d'une période : une ligne par appareil et par
     * créneau de 5 minutes, avec le prix et le coût selon le tarif choisi.
     *
     * @param historique l'historique
     * @param debut      début de la période (inclus)
     * @param fin        fin de la période (exclue)
     * @param tarif      le tarif utilisé pour les coûts
     * @return le texte CSV (sans BOM)
     */
    public static String consommation(HistoriqueConsommation historique, LocalDateTime debut, LocalDateTime fin,
                                      Tarif tarif) {
        StringBuilder csv = new StringBuilder();
        ligne(csv, Messages.t("export.date"), Messages.t("export.heure"), Messages.t("export.appareil"),
                Messages.t("export.piece"), Messages.t("export.type"), Messages.t("export.energie"),
                Messages.t("export.prix"), Messages.t("export.cout"), Messages.t("export.heureCreuse"));
        List<Enregistrement> enregistrements = historique.enregistrements(debut, fin).stream()
                .sorted(Comparator.comparing(Enregistrement::creneau)
                        .thenComparing(e -> e.appareil().getNom()))
                .toList();
        for (Enregistrement e : enregistrements) {
            double prix = tarif.prixKwh(e.creneau());
            ligne(csv, e.creneau().format(DATE), e.creneau().format(HEURE), e.appareil().getNom(),
                    e.appareil().getPiece().map(Piece::getNom).orElse(""), Messages.t("type." + e.appareil().getType().name()),
                    nombre(e.energieKwh(), 5), nombre(prix, 2), nombre(e.energieKwh() * prix, 5),
                    Messages.t(tarif.estHeureCreuse(e.creneau()) ? "commun.oui" : "commun.non"));
        }
        return csv.toString();
    }

    /**
     * Exporte une liste d'appareils (par exemple le résultat d'une recherche).
     *
     * @param appareils les appareils
     * @return le texte CSV (sans BOM)
     */
    public static String appareils(List<Appareil> appareils) {
        StringBuilder csv = new StringBuilder();
        ligne(csv, Messages.t("export.numero"), Messages.t("export.appareil"), Messages.t("export.piece"),
                Messages.t("export.type"), Messages.t("export.etat"), Messages.t("export.puissance"),
                Messages.t("export.energieTotale"));
        for (Appareil a : appareils) {
            String etat = a instanceof Allumable allumable
                    ? Messages.t(allumable.estAllume() ? "export.allume" : "export.eteint") : "";
            ligne(csv, String.valueOf(a.getId()), a.getNom(), a.getPiece().map(Piece::getNom).orElse(""),
                    Messages.t("type." + a.getType().name()), etat, nombre(a.getPuissanceActuelle(), 1),
                    nombre(a.getEnergieConsommee(), 4));
        }
        return csv.toString();
    }

    /**
     * Enregistre un texte CSV dans un fichier, en UTF-8 avec BOM.
     *
     * @param fichier le fichier à créer (remplacé s'il existe)
     * @param csv     le texte produit par {@link #consommation} ou {@link #appareils}
     * @throws IOException si le fichier ne peut pas être écrit
     */
    public static void ecrire(Path fichier, String csv) throws IOException {
        Files.writeString(fichier, BOM + csv, StandardCharsets.UTF_8);
    }

    /**
     * Protège un champ : entre guillemets s'il contient le séparateur, des guillemets ou un
     * retour à la ligne.
     *
     * @param valeur le texte du champ
     * @return le champ prêt à écrire
     */
    static String champ(String valeur) {
        if (valeur == null) {
            return "";
        }
        if (valeur.indexOf(SEPARATEUR) >= 0 || valeur.indexOf('"') >= 0 || valeur.indexOf('\n') >= 0
                || valeur.indexOf('\r') >= 0) {
            return '"' + valeur.replace("\"", "\"\"") + '"';
        }
        return valeur;
    }

    private static void ligne(StringBuilder csv, String... champs) {
        for (int i = 0; i < champs.length; i++) {
            if (i > 0) {
                csv.append(SEPARATEUR);
            }
            csv.append(champ(champs[i]));
        }
        csv.append(FIN_LIGNE);
    }

    // Virgule décimale, comme dans un Excel français.
    private static String nombre(double valeur, int decimales) {
        return String.format(Locale.FRANCE, "%." + decimales + "f", valeur).replace('\u00A0', ' ');
    }
}
