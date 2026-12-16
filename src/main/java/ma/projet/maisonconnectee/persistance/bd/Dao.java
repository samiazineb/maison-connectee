package ma.projet.maisonconnectee.persistance.bd;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Objet d'accès aux données (DAO) : les opérations CRUD d'une table, identifiée par un
 * numéro entier.
 *
 * <p>Interface générique : {@code Dao<PieceEntite>}, {@code Dao<AppareilEntite>}… offrent
 * les mêmes opérations, chacun pour sa table. Les erreurs SQL sont signalées par
 * {@link SQLException} : c'est à l'appelant (le dépôt) de décider quoi en faire, par exemple
 * annuler toute la transaction.
 *
 * @param <T> le type d'entité (une ligne de la table)
 */
public interface Dao<T> {

    /**
     * Lit toutes les lignes, dans l'ordre d'affichage.
     *
     * @return les entités
     * @throws SQLException en cas d'erreur de la base
     */
    List<T> trouverTous() throws SQLException;

    /**
     * Lit une ligne par son numéro.
     *
     * @param id le numéro
     * @return l'entité, ou {@link Optional#empty()} si elle n'existe pas
     * @throws SQLException en cas d'erreur de la base
     */
    Optional<T> trouverParId(int id) throws SQLException;

    /**
     * Ajoute une ligne (Create).
     *
     * @param entite l'entité à ajouter
     * @return le numéro de la nouvelle ligne
     * @throws SQLException en cas d'erreur de la base (contrainte violée…)
     */
    int inserer(T entite) throws SQLException;

    /**
     * Modifie une ligne existante (Update).
     *
     * @param entite l'entité, avec son numéro
     * @return vrai si une ligne a été modifiée
     * @throws SQLException en cas d'erreur de la base
     */
    boolean modifier(T entite) throws SQLException;

    /**
     * Supprime une ligne (Delete).
     *
     * @param id le numéro de la ligne
     * @return vrai si une ligne a été supprimée
     * @throws SQLException en cas d'erreur de la base
     */
    boolean supprimer(int id) throws SQLException;

    /**
     * Compte les lignes de la table.
     *
     * @return le nombre de lignes
     * @throws SQLException en cas d'erreur de la base
     */
    int compter() throws SQLException;
}
