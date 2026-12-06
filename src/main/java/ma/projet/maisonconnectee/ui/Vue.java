package ma.projet.maisonconnectee.ui;

/**
 * Les écrans de l'application, dans l'ordre de la barre latérale (T3.1).
 *
 * <p>Chaque écran connaît son libellé, son sous-titre et son fichier FXML. La barre latérale
 * est construite automatiquement à partir de cette enum : pour ajouter un écran, il suffit
 * d'ajouter une constante ici et le fichier FXML correspondant.
 */
public enum Vue {

    TABLEAU_DE_BORD("Tableau de bord", "Voici l'état de votre maison", "tableau-de-bord.fxml"),
    PIECES("Pièces & Appareils", "Pilotez chaque appareil, pièce par pièce", "pieces.fxml"),
    PLAN("Plan de la maison", "Jumeau numérique : votre maison en direct", "plan.fxml"),
    SCENARIOS("Scénarios", "Lancez plusieurs actions en un clic", "scenarios.fxml"),
    REGLES("Règles", "La maison réagit toute seule", "regles.fxml"),
    CONSOMMATION("Consommation", "Suivez votre consommation et son coût", "consommation.fxml"),
    ASSISTANT("Assistant IA", "Pilotez la maison en langage naturel", "assistant.fxml"),
    REGLAGES("Réglages", "Préférences de l'application", "reglages.fxml");

    /** Dossier des fichiers FXML, dans {@code src/main/resources}. */
    private static final String DOSSIER = "/ma/projet/maisonconnectee/ui/";

    private final String libelle;
    private final String sousTitre;
    private final String fichierFxml;

    Vue(String libelle, String sousTitre, String fichierFxml) {
        this.libelle = libelle;
        this.sousTitre = sousTitre;
        this.fichierFxml = fichierFxml;
    }

    /**
     * Retourne le nom affiché dans la barre latérale et en titre de l'écran.
     *
     * @return par exemple {@code "Tableau de bord"}
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * Retourne la phrase affichée sous le titre de l'écran.
     *
     * @return le sous-titre
     */
    public String getSousTitre() {
        return sousTitre;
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
