package ma.projet.maisonconnectee.ui;

import java.time.LocalDateTime;
import java.util.Objects;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.persistance.DepotEtat;
import ma.projet.maisonconnectee.persistance.PersistanceException;

/**
 * Sauvegarde l'état de l'application dans un dépôt (T11.1) : automatiquement à intervalle
 * régulier et à la fermeture, ou à la demande depuis l'écran « Réglages ».
 *
 * <p>Il fait le lien entre le contexte (ce qu'il faut sauvegarder) et le dépôt (où le ranger) :
 * aucun des deux ne connaît l'autre.
 */
public class ServiceSauvegarde {

    private static final Logger log = LoggerFactory.getLogger(ServiceSauvegarde.class);

    private final DepotEtat depot;
    private final ContexteApplication contexte;
    private final Runnable recommencement;
    private final ReadOnlyObjectWrapper<LocalDateTime> derniere = new ReadOnlyObjectWrapper<>(this, "derniere");
    private volatile boolean active = true;

    /**
     * Crée le service.
     *
     * @param depot          où ranger les données
     * @param contexte       l'application à sauvegarder
     * @param recommencement action qui repart de la maison de démonstration (fournie par la fenêtre)
     */
    public ServiceSauvegarde(DepotEtat depot, ContexteApplication contexte, Runnable recommencement) {
        this.depot = Objects.requireNonNull(depot, "Le dépôt est obligatoire");
        this.contexte = Objects.requireNonNull(contexte, "Le contexte est obligatoire");
        this.recommencement = Objects.requireNonNull(recommencement);
    }

    /**
     * Sauvegarde tout l'état maintenant.
     *
     * @throws PersistanceException si l'écriture échoue
     */
    public synchronized void sauvegarder() {
        if (!active) {
            return;
        }
        depot.sauvegarder(contexte.capturer());
        derniere.set(LocalDateTime.now());
        log.info("État sauvegardé ({})", depot.emplacement());
    }

    /**
     * Sauvegarde sans lever d'exception : utilisé par la sauvegarde automatique.
     *
     * @return {@code null} si tout va bien, sinon le message d'erreur
     */
    public String sauvegarderSansErreur() {
        try {
            sauvegarder();
            return null;
        } catch (PersistanceException e) {
            log.error("Sauvegarde automatique impossible", e);
            return e.getMessage();
        }
    }

    /**
     * Efface la sauvegarde et repart de la maison de démonstration. Ce service ne sauvegarde
     * plus rien ensuite : c'est le nouveau contexte qui prend le relais.
     */
    public synchronized void recommencer() {
        active = false;
        depot.effacer();
        recommencement.run();
    }

    /** @return où les données sont rangées (chemin du fichier) */
    public String emplacement() {
        return depot.emplacement();
    }

    /** @return l'heure réelle de la dernière sauvegarde (vide tant qu'aucune n'a été faite) */
    public ReadOnlyObjectProperty<LocalDateTime> derniereSauvegardeProperty() {
        return derniere.getReadOnlyProperty();
    }

    /** @return {@code false} une fois que l'on a demandé à recommencer */
    public boolean estActive() {
        return active;
    }
}
