package ma.projet.maisonconnectee.ui;

import ma.projet.maisonconnectee.i18n.Messages;

/**
 * Les écrans de l'application, dans l'ordre de la barre latérale (T3.1).
 *
 * <p>Chaque écran connaît son fichier FXML ; son libellé et son sous-titre sont traduits
 * (clés {@code vue.<NOM>.titre} et {@code vue.<NOM>.sousTitre}, T11.2). La barre latérale
 * est construite automatiquement à partir de cette enum : pour ajouter un écran, il suffit
 * d'ajouter une constante ici et le fichier FXML correspondant.
 */
public enum Vue {

    /** Vue d'ensemble : indicateurs et appareils les plus gourmands (phase 3). */
    TABLEAU_DE_BORD("tableau-de-bord.fxml"),
    /** Pilotage de chaque appareil, pièce par pièce (phase 3). */
    PIECES("pieces.fxml"),
    /** Jumeau numérique : plan 2D et maquette 3D (phase 4). */
    PLAN("plan.fxml"),
    /** Scénarios : plusieurs actions en un clic (phase 5). */
    SCENARIOS("scenarios.fxml"),
    /** Règles d'automatisation (phase 6). */
    REGLES("regles.fxml"),
    /** Historique de consommation et coût (phase 7). */
    CONSOMMATION("consommation.fxml"),
    /** IA analytique : prévision, anomalies, conseils et règles suggérées (phase 8). */
    ANALYSES("analyses.fxml"),
    /** Assistant en langage naturel. */
    ASSISTANT("assistant.fxml"),
    /** Administration : CRUD des pièces, des appareils et des comptes (administrateur seulement). */
    ADMINISTRATION("administration.fxml"),
    /** Préférences de l'application (thème...). */
    REGLAGES("reglages.fxml");

    /** Dossier des fichiers FXML, dans {@code src/main/resources}. */
    private static final String DOSSIER = "/ma/projet/maisonconnectee/ui/";

    private final String fichierFxml;

    Vue(String fichierFxml) {
        this.fichierFxml = fichierFxml;
    }

    /**
     * Retourne le nom affiché dans la barre latérale et en titre de l'écran.
     *
     * @return par exemple {@code "Tableau de bord"}, dans la langue choisie (T11.2)
     */
    public String getLibelle() {
        return Messages.t("vue." + name() + ".titre");
    }

    /**
     * Retourne la phrase affichée sous le titre de l'écran.
     *
     * @return le sous-titre, dans la langue choisie
     */
    public String getSousTitre() {
        return Messages.t("vue." + name() + ".sousTitre");
    }

    /**
     * Retourne le chemin du fichier FXML de l'écran, utilisable avec {@code getResource()}.
     *
     * @return par exemple {@code "/ma/projet/maisonconnectee/ui/pieces.fxml"}
     */
    public String getCheminFxml() {
        return DOSSIER + fichierFxml;
    }
}
