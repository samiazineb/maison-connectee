package ma.projet.maisonconnectee.persistance;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dépôt qui garde la dernière sauvegarde en mémoire (T11.1) : pratique pour les tests, qui ne
 * doivent pas écrire dans le dossier de l'utilisateur.
 */
public class DepotMemoire implements DepotEtat {

    private volatile EtatSauvegarde etat;
    private final AtomicInteger nombreSauvegardes = new AtomicInteger();

    @Override
    public Optional<EtatSauvegarde> charger() {
        return Optional.ofNullable(etat);
    }

    @Override
    public void sauvegarder(EtatSauvegarde nouvelEtat) {
        this.etat = nouvelEtat;
        nombreSauvegardes.incrementAndGet();
    }

    @Override
    public void effacer() {
        etat = null;
    }

    @Override
    public String emplacement() {
        return "mémoire";
    }

    /**
     * Retourne le nombre de sauvegardes reçues.
     *
     * @return le nombre d'appels à {@link #sauvegarder(EtatSauvegarde)}
     */
    public int getNombreSauvegardes() {
        return nombreSauvegardes.get();
    }
}
