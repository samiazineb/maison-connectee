package ma.projet.maisonconnectee.persistance.bd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Base commune des DAO écrits en JDBC (patron <em>Patron de méthode</em>).
 *
 * <p>Les opérations communes ({@link #trouverTous()}, {@link #trouverParId(int)},
 * {@link #supprimer(int)}, {@link #compter()}) sont écrites une seule fois ici ; chaque DAO
 * fournit seulement ce qui lui est propre : le nom de sa table, comment lire une ligne
 * ({@link #lire(ResultSet)}), comment l'insérer et la modifier.
 *
 * <p>Un DAO travaille sur une connexion qu'on lui donne : plusieurs DAO peuvent ainsi
 * partager la même transaction (tout est enregistré, ou rien).
 *
 * @param <T> le type d'entité
 */
public abstract class DaoJdbc<T> implements Dao<T> {

    /** La connexion utilisée par ce DAO (fermée par celui qui l'a ouverte). */
    protected final Connection connexion;

    /**
     * Crée le DAO.
     *
     * @param connexion la connexion à utiliser
     */
    protected DaoJdbc(Connection connexion) {
        this.connexion = Objects.requireNonNull(connexion, "La connexion est obligatoire");
    }

    /**
     * Retourne le nom de la table.
     *
     * @return par exemple {@code "piece"}
     */
    protected abstract String table();

    /**
     * Retourne l'ordre de tri utilisé par {@link #trouverTous()}.
     *
     * @return une clause SQL, par exemple {@code "ordre, id"}
     */
    protected String ordreDeTri() {
        return "id";
    }

    /**
     * Transforme la ligne courante en entité.
     *
     * @param ligne le résultat, placé sur une ligne
     * @return l'entité
     * @throws SQLException en cas d'erreur de lecture
     */
    protected abstract T lire(ResultSet ligne) throws SQLException;

    @Override
    public List<T> trouverTous() throws SQLException {
        return lister("SELECT * FROM " + table() + " ORDER BY " + ordreDeTri());
    }

    @Override
    public Optional<T> trouverParId(int id) throws SQLException {
        List<T> trouves = lister("SELECT * FROM " + table() + " WHERE id = ?", id);
        return trouves.isEmpty() ? Optional.empty() : Optional.of(trouves.get(0));
    }

    @Override
    public boolean supprimer(int id) throws SQLException {
        return executer("DELETE FROM " + table() + " WHERE id = ?", id) > 0;
    }

    @Override
    public int compter() throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement("SELECT COUNT(*) FROM " + table());
             ResultSet resultat = requete.executeQuery()) {
            resultat.next();
            return resultat.getInt(1);
        }
    }

    /**
     * Supprime toutes les lignes de la table.
     *
     * @return le nombre de lignes supprimées
     * @throws SQLException en cas d'erreur de la base
     */
    public int supprimerTout() throws SQLException {
        return executer("DELETE FROM " + table());
    }

    // ----- Outils pour les DAO -----

    /**
     * Exécute une requête de lecture et lit chaque ligne avec {@link #lire(ResultSet)}.
     *
     * @param sql        la requête, avec des {@code ?}
     * @param parametres les valeurs des {@code ?}, dans l'ordre
     * @return les entités lues
     * @throws SQLException en cas d'erreur de la base
     */
    protected List<T> lister(String sql, Object... parametres) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            lier(requete, parametres);
            try (ResultSet resultat = requete.executeQuery()) {
                List<T> entites = new ArrayList<>();
                while (resultat.next()) {
                    entites.add(lire(resultat));
                }
                return entites;
            }
        }
    }

    /**
     * Exécute une requête de modification (INSERT, UPDATE, DELETE).
     *
     * @param sql        la requête, avec des {@code ?}
     * @param parametres les valeurs des {@code ?}
     * @return le nombre de lignes touchées
     * @throws SQLException en cas d'erreur de la base
     */
    protected int executer(String sql, Object... parametres) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            lier(requete, parametres);
            return requete.executeUpdate();
        }
    }

    /**
     * Exécute un INSERT et retourne le numéro créé par la base (AUTO_INCREMENT).
     *
     * @param sql        la requête INSERT
     * @param parametres les valeurs des {@code ?}
     * @return le numéro de la nouvelle ligne
     * @throws SQLException en cas d'erreur de la base
     */
    protected int insererAvecCle(String sql, Object... parametres) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            lier(requete, parametres);
            requete.executeUpdate();
            try (ResultSet cles = requete.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new SQLException("La base n'a pas renvoyé de numéro pour " + table());
                }
                return cles.getInt(1);
            }
        }
    }

    /**
     * Donne leurs valeurs aux {@code ?} d'une requête. Les énumérations sont enregistrées
     * par leur nom ; {@code null} devient NULL.
     *
     * @param requete    la requête préparée
     * @param parametres les valeurs
     * @throws SQLException en cas d'erreur
     */
    protected static void lier(PreparedStatement requete, Object... parametres) throws SQLException {
        for (int i = 0; i < parametres.length; i++) {
            Object valeur = parametres[i];
            int position = i + 1;
            switch (valeur) {
                case null -> requete.setNull(position, Types.NULL);
                case Enum<?> e -> requete.setString(position, e.name());
                case LocalDateTime instant -> requete.setObject(position, instant);
                case LocalTime heure -> requete.setObject(position, heure);
                default -> requete.setObject(position, valeur);
            }
        }
    }

    // ----- Lecture des colonnes qui peuvent être NULL -----

    /**
     * Lit un entier qui peut être NULL.
     *
     * @param ligne   le résultat
     * @param colonne le nom de la colonne
     * @return la valeur, ou {@code null}
     * @throws SQLException en cas d'erreur
     */
    protected static Integer entier(ResultSet ligne, String colonne) throws SQLException {
        int valeur = ligne.getInt(colonne);
        return ligne.wasNull() ? null : valeur;
    }

    /**
     * Lit un entier long qui peut être NULL.
     *
     * @param ligne   le résultat
     * @param colonne le nom de la colonne
     * @return la valeur, ou {@code null}
     * @throws SQLException en cas d'erreur
     */
    protected static Long entierLong(ResultSet ligne, String colonne) throws SQLException {
        long valeur = ligne.getLong(colonne);
        return ligne.wasNull() ? null : valeur;
    }

    /**
     * Lit un nombre décimal qui peut être NULL.
     *
     * @param ligne   le résultat
     * @param colonne le nom de la colonne
     * @return la valeur, ou {@code null}
     * @throws SQLException en cas d'erreur
     */
    protected static Double decimal(ResultSet ligne, String colonne) throws SQLException {
        double valeur = ligne.getDouble(colonne);
        return ligne.wasNull() ? null : valeur;
    }

    /**
     * Lit un booléen qui peut être NULL.
     *
     * @param ligne   le résultat
     * @param colonne le nom de la colonne
     * @return la valeur, ou {@code null}
     * @throws SQLException en cas d'erreur
     */
    protected static Boolean booleen(ResultSet ligne, String colonne) throws SQLException {
        boolean valeur = ligne.getBoolean(colonne);
        return ligne.wasNull() ? null : valeur;
    }

    /**
     * Lit une date et heure qui peut être NULL.
     *
     * @param ligne   le résultat
     * @param colonne le nom de la colonne
     * @return la valeur, ou {@code null}
     * @throws SQLException en cas d'erreur
     */
    protected static LocalDateTime dateHeure(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, LocalDateTime.class);
    }

    /**
     * Lit une heure qui peut être NULL.
     *
     * @param ligne   le résultat
     * @param colonne le nom de la colonne
     * @return la valeur, ou {@code null}
     * @throws SQLException en cas d'erreur
     */
    protected static LocalTime heure(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, LocalTime.class);
    }

    /**
     * Lit une énumération enregistrée par son nom (NULL donne {@code null}).
     *
     * @param ligne   le résultat
     * @param colonne le nom de la colonne
     * @param type    la classe de l'énumération
     * @param <E>     le type de l'énumération
     * @return la valeur, ou {@code null}
     * @throws SQLException si le nom est inconnu
     */
    protected static <E extends Enum<E>> E enumeration(ResultSet ligne, String colonne, Class<E> type)
            throws SQLException {
        String nom = ligne.getString(colonne);
        if (nom == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, nom.strip());
        } catch (IllegalArgumentException e) {
            throw new SQLException("Valeur inconnue « " + nom + " » dans la colonne " + colonne, e);
        }
    }
}
