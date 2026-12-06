package ma.projet.maisonconnectee.ia;

/**
 * Ce que tout modèle d'IA de l'application sait dire de lui-même (T8.1).
 *
 * <p>C'est l'interface commune aux trois familles de modèles : {@link Predicteur},
 * {@link DetecteurAnomalie} et {@link Recommandeur}. L'interface graphique peut ainsi afficher
 * n'importe quel modèle (son nom dans une liste de choix, sa description en aide) sans connaître
 * sa classe, qu'il calcule dans l'application ou qu'il interroge un service distant.
 */
public interface ModeleIA {

    /**
     * Retourne le nom court du modèle, affiché dans les listes de choix.
     *
     * @return par exemple « Moyenne mobile (7 j) »
     */
    String getNom();

    /**
     * Explique en une phrase comment le modèle travaille.
     *
     * @return une description lisible par l'utilisateur
     */
    String decrire();
}
