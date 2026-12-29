package ma.projet.maisonconnectee.ui;

import java.io.File;
import java.io.IOException;
import java.util.Optional;

import javafx.scene.Node;
import javafx.stage.FileChooser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.export.ExportCsv;
import ma.projet.maisonconnectee.i18n.Messages;

/**
 * Demande où enregistrer un export CSV (boîte « Enregistrer sous ») puis écrit le fichier.
 */
public final class EnregistreurCsv {

    private static final Logger log = LoggerFactory.getLogger(EnregistreurCsv.class);

    private EnregistreurCsv() {
        // Classe utilitaire.
    }

    /**
     * Propose un fichier puis y écrit le CSV.
     *
     * @param source      un élément de l'écran (pour trouver la fenêtre)
     * @param nomParDefaut le nom de fichier proposé, par exemple {@code appareils.csv}
     * @param csv         le texte CSV
     * @return le message à afficher (succès ou erreur), vide si l'utilisateur a annulé
     */
    public static Optional<String> enregistrer(Node source, String nomParDefaut, String csv) {
        FileChooser choix = new FileChooser();
        choix.setTitle(Messages.t("export.titre"));
        choix.setInitialFileName(nomParDefaut);
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File fichier = choix.showSaveDialog(source.getScene() == null ? null : source.getScene().getWindow());
        if (fichier == null) {
            return Optional.empty();
        }
        try {
            ExportCsv.ecrire(fichier.toPath(), csv);
            log.info("Export CSV écrit : {}", fichier);
            return Optional.of("✓  " + Messages.t("export.reussi", fichier.getName(), csv.lines().count() - 1));
        } catch (IOException e) {
            log.error("Export CSV impossible : {}", fichier, e);
            return Optional.of("⚠  " + Messages.t("export.echec", e.getMessage()));
        }
    }
}
