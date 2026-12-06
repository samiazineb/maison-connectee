package ma.projet.maisonconnectee.ui;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;

/**
 * Les thèmes de l'application (T3.5).
 *
 * <p>Chaque thème combine deux couches :
 * <ul>
 *   <li>un thème <b>AtlantaFX</b> (bibliothèque de thèmes modernes pour JavaFX), qui redessine
 *       tous les contrôles standard (boutons, curseurs, bulles d'aide...) ;</li>
 *   <li>notre propre palette (fichier {@code style.css}), activée par une classe CSS sur la
 *       racine de la fenêtre : rien pour le thème sombre, {@code clair} pour le thème clair.</li>
 * </ul>
 */
public enum Theme {

    SOMBRE("Sombre", new PrimerDark().getUserAgentStylesheet(), null),
    CLAIR("Clair", new PrimerLight().getUserAgentStylesheet(), "clair");

    private final String libelle;
    private final String feuilleAtlantaFx;
    private final String classeCss;

    Theme(String libelle, String feuilleAtlantaFx, String classeCss) {
        this.libelle = libelle;
        this.feuilleAtlantaFx = feuilleAtlantaFx;
        this.classeCss = classeCss;
    }

    /**
     * Retourne le nom affiché du thème.
     *
     * @return par exemple {@code "Sombre"}
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * Retourne la feuille de style AtlantaFX du thème.
     *
     * @return l'adresse de la feuille, à passer à {@code Application.setUserAgentStylesheet}
     */
    public String getFeuilleAtlantaFx() {
        return feuilleAtlantaFx;
    }

    /**
     * Retourne la classe CSS ajoutée à la racine pour ce thème.
     *
     * @return la classe, ou {@code null} si aucune (thème par défaut)
     */
    public String getClasseCss() {
        return classeCss;
    }

    /**
     * Retourne l'autre thème (pour le bouton de bascule).
     *
     * @return {@link #CLAIR} pour {@link #SOMBRE}, et inversement
     */
    public Theme inverse() {
        return this == SOMBRE ? CLAIR : SOMBRE;
    }
}
