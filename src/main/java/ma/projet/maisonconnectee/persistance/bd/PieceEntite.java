package ma.projet.maisonconnectee.persistance.bd;

/**
 * Une ligne de la table {@code piece}.
 *
 * @param id    le numéro (0 pour une pièce pas encore enregistrée)
 * @param nom   le nom, unique dans la maison
 * @param ordre la position d'affichage
 */
public record PieceEntite(int id, String nom, int ordre) {
}
