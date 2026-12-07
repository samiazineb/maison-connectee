package ma.projet.maisonconnectee.persistance;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dépôt qui range l'état dans un fichier JSON lisible (T11.1), avec la bibliothèque Jackson.
 *
 * <p>L'écriture est <b>atomique</b> : on écrit d'abord un fichier temporaire, puis on le met à
 * la place de l'ancien en une seule opération. Si l'application s'arrête au milieu (coupure,
 * plantage), l'ancienne sauvegarde reste intacte : on ne se retrouve jamais avec un fichier à
 * moitié écrit.
 *
 * <p>Si le fichier est illisible (modifié à la main, format trop récent…), une copie est
 * mise de côté ({@code .illisible}) avant de signaler l'erreur : elle ne sera pas écrasée par
 * la sauvegarde suivante.
 */
public class DepotJson implements DepotEtat {

    private static final Logger log = LoggerFactory.getLogger(DepotJson.class);

    private final Path fichier;
    private final ObjectMapper json;

    /**
     * Crée un dépôt qui utilise ce fichier. Le dossier est créé à la première sauvegarde.
     *
     * @param fichier le chemin du fichier JSON
     */
    public DepotJson(Path fichier) {
        this.fichier = Objects.requireNonNull(fichier, "Le fichier est obligatoire").toAbsolutePath();
        this.json = new ObjectMapper()
                .enable(SerializationFeature.INDENT_OUTPUT)
                // Un champ inconnu (ajouté par une version plus récente) est simplement ignoré.
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .setSerializationInclusion(JsonInclude.Include.NON_NULL);
    }

    @Override
    public Optional<EtatSauvegarde> charger() {
        if (!Files.isRegularFile(fichier)) {
            return Optional.empty();
        }
        EtatSauvegarde etat;
        try {
            etat = json.readValue(fichier.toFile(), EtatSauvegarde.class);
        } catch (IOException e) {
            mettreDeCote();
            throw new PersistanceException("Sauvegarde illisible (" + fichier.getFileName() + ") : "
                    + (e instanceof JsonProcessingException j ? j.getOriginalMessage() : e.getMessage()), e);
        }
        if (etat == null || etat.version() < 1 || etat.version() > EtatSauvegarde.VERSION) {
            mettreDeCote();
            throw new PersistanceException("Format de sauvegarde inconnu (version "
                    + (etat == null ? "?" : etat.version()) + ")");
        }
        log.info("Sauvegarde relue : {}", fichier);
        return Optional.of(etat);
    }

    @Override
    public void sauvegarder(EtatSauvegarde etat) {
        Objects.requireNonNull(etat, "L'état est obligatoire");
        Path temporaire = fichier.resolveSibling(fichier.getFileName() + ".tmp");
        try {
            Files.createDirectories(fichier.getParent());
            json.writeValue(temporaire.toFile(), etat);
            try {
                Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING);
            }
            log.debug("État sauvegardé dans {}", fichier);
        } catch (IOException e) {
            throw new PersistanceException("Impossible d'écrire la sauvegarde " + fichier + " : " + e.getMessage(), e);
        }
    }

    @Override
    public void effacer() {
        try {
            Files.deleteIfExists(fichier);
        } catch (IOException e) {
            throw new PersistanceException("Impossible d'effacer la sauvegarde " + fichier + " : " + e.getMessage(), e);
        }
    }

    @Override
    public String emplacement() {
        return fichier.toString();
    }

    /**
     * Retourne le chemin du fichier de sauvegarde.
     *
     * @return le chemin absolu
     */
    public Path getFichier() {
        return fichier;
    }

    // Garde une copie du fichier illisible, pour ne pas la perdre à la prochaine sauvegarde.
    private void mettreDeCote() {
        Path copie = fichier.resolveSibling(fichier.getFileName() + ".illisible");
        try {
            Files.copy(fichier, copie, StandardCopyOption.REPLACE_EXISTING);
            log.warn("Sauvegarde illisible : copie gardée dans {}", copie);
        } catch (IOException e) {
            log.warn("Impossible de garder une copie de la sauvegarde illisible : {}", e.getMessage());
        }
    }
}
