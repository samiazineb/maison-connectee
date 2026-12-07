package ma.projet.maisonconnectee.persistance;

import java.util.Optional;

/**
 * Lieu où l'état de l'application est rangé entre deux lancements (T11.1).
 *
 * <p>C'est le pattern <b>Repository</b> (dépôt) : le reste du programme sauvegarde et recharge
 * sans savoir <i>où</i> ni <i>comment</i> les données sont stockées. {@link DepotJson} écrit un
 * fichier JSON ; {@link DepotMemoire} garde tout en mémoire pour les tests. Passer un jour à
 * SQLite ne demanderait qu'une nouvelle classe, sans toucher au reste.
 */
public interface DepotEtat {

    /**
     * Relit l'état sauvegardé.
     *
     * @return l'état, ou {@link Optional#empty()} s'il n'y a encore aucune sauvegarde
     * @throws PersistanceException si la sauvegarde existe mais ne peut pas être lue
     */
    Optional<EtatSauvegarde> charger();

    /**
     * Enregistre l'état, en remplaçant la sauvegarde précédente.
     *
     * @param etat l'état à enregistrer
     * @throws PersistanceException si l'écriture échoue
     */
    void sauvegarder(EtatSauvegarde etat);

    /**
     * Efface la sauvegarde : le prochain lancement repartira de la maison de démonstration.
     *
     * @throws PersistanceException si l'effacement échoue
     */
    void effacer();

    /**
     * Décrit où les données sont rangées, pour l'afficher à l'utilisateur.
     *
     * @return par exemple le chemin du fichier
     */
    String emplacement();
}
