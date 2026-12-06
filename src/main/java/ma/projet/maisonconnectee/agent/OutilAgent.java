package ma.projet.maisonconnectee.agent;

import java.util.List;

/**
 * Une action que l'assistant sait faire : allumer, régler une température, activer un scénario,
 * donner la consommation... (T9.1).
 *
 * <p>Chaque outil a un <b>identifiant</b> stable ({@code "allumer"}, {@code "activer_scenario"}),
 * une description et des paramètres. On l'appelle avec {@link #executer(Arguments)} : le parseur
 * local (T9.2) et Claude (T9.3) passent par exactement le même code. C'est une interface :
 * le {@link CatalogueActions} traite tous les outils de la même façon (<b>polymorphisme</b>).
 */
public interface OutilAgent {

    /**
     * Retourne l'identifiant de l'outil.
     *
     * @return par exemple {@code "regler_temperature"} (lettres minuscules et « _ » seulement)
     */
    String getId();

    /**
     * Décrit ce que fait l'outil (lu par Claude pour choisir ses outils).
     *
     * @return une ou deux phrases en français
     */
    String getDescription();

    /**
     * Retourne les paramètres de l'outil.
     *
     * @return une liste non modifiable, éventuellement vide
     */
    List<ParametreOutil> getParametres();

    /**
     * Exécute l'outil.
     *
     * @param arguments les arguments, par nom de paramètre
     * @return le compte rendu
     * @throws ArgumentInvalideException si les arguments ne permettent pas d'agir (pièce
     *                                   inconnue, demande ambiguë...)
     */
    ResultatOutil executer(Arguments arguments);
}
