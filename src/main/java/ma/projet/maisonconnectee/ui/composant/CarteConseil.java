package ma.projet.maisonconnectee.ui.composant;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.Formats;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;

/**
 * Un conseil d'économie dans l'écran « Analyses IA » (T8.2) : la pastille de son thème, son titre,
 * l'explication chiffrée, l'économie estimée par mois et, quand l'application peut l'appliquer
 * elle-même, un bouton (« Éteindre », « Fermer », « Choisir ce tarif »).
 *
 * <p>La carte n'exécute rien : elle prévient le contrôleur par une <b>fonction de rappel</b>. On
 * la met à jour sans la recréer ({@link #afficher}) : l'écran se rafraîchit à chaque battement de
 * l'horloge, et un bouton recréé pendant qu'on clique dessus perdrait le clic.
 */
public class CarteConseil extends HBox {

    private final Label pastille = new Label();
    private final Label theme = new Label();
    private final Label titre = new Label();
    private final Label detail = new Label();
    private final Label economie = new Label();
    private final Button boutonGeste = new Button();
    private final Tooltip aideGeste = new Tooltip();
    private Recommandation conseil;

    /**
     * Crée une carte vide ; {@link #afficher} lui donne son contenu.
     *
     * @param appliquer appelé avec le conseil quand on clique sur son bouton
     */
    public CarteConseil(Consumer<Recommandation> appliquer) {
        getStyleClass().add("carte-conseil");
        setAlignment(Pos.TOP_LEFT);

        pastille.getStyleClass().add("pastille-conseil");
        pastille.setMinWidth(Region.USE_PREF_SIZE);
        theme.getStyleClass().add("theme-conseil");
        titre.getStyleClass().add("titre-conseil");
        titre.setWrapText(true);
        detail.getStyleClass().add("detail-conseil");
        detail.setWrapText(true);
        VBox textes = new VBox(3, theme, titre, detail);
        textes.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(textes, Priority.ALWAYS);

        economie.getStyleClass().add("economie-conseil");
        economie.setMinWidth(Region.USE_PREF_SIZE);
        boutonGeste.getStyleClass().add("bouton-principal");
        boutonGeste.setMinWidth(Region.USE_PREF_SIZE);
        boutonGeste.setTooltip(aideGeste);
        boutonGeste.setOnAction(e -> appliquer.accept(conseil));
        VBox droite = new VBox(10, economie, boutonGeste);
        droite.setAlignment(Pos.TOP_RIGHT);
        droite.setMinWidth(Region.USE_PREF_SIZE);

        getChildren().addAll(pastille, textes, droite);
    }

    /**
     * Affiche un conseil (ou sa nouvelle version : les chiffres changent avec le temps).
     *
     * @param conseil le conseil
     */
    public void afficher(Recommandation conseil) {
        this.conseil = conseil;
        // Une classe CSS par thème colore la pastille : conseil-usage, conseil-tarif...
        getStyleClass().removeIf(c -> c.startsWith("conseil-"));
        getStyleClass().add("conseil-" + conseil.categorie().name().toLowerCase(Locale.ROOT).replace('_', '-'));
        pastille.setText(conseil.categorie().getSymbole());
        theme.setText(Messages.t("categorie." + conseil.categorie().name()).toUpperCase(Messages.locale()));
        titre.setText(conseil.titre());
        detail.setText(conseil.detail());

        boolean chiffree = conseil.economieMadMois() >= 0.005;
        economie.setText(chiffree ? "≈ " + Messages.t("conseil.parMois", Formats.mad(conseil.economieMadMois())) : "");
        montrer(economie, chiffree);

        String libelle = libelleGeste(conseil.geste());
        boutonGeste.setText(libelle);
        aideGeste.setText(aideGeste(conseil.geste()));
        montrer(boutonGeste, !libelle.isEmpty());
    }

    /**
     * Retourne le texte du bouton qui applique un geste.
     *
     * @param geste le geste conseillé
     * @return par exemple « Éteindre » ou « Choisir ce tarif » ; vide s'il n'y a rien à faire
     */
    static String libelleGeste(Geste geste) {
        // Interface scellée : le compilateur vérifie que les trois gestes sont traités.
        return switch (geste) {
            case Geste.Aucun aucun -> "";
            case Geste.Agir(Operation operation, List<String> appareils) -> Libelles.operation(operation);
            case Geste.ChoisirTarif choix -> Messages.t("conseil.choisirTarif");
        };
    }

    private static String aideGeste(Geste geste) {
        return switch (geste) {
            case Geste.Aucun aucun -> "";
            case Geste.Agir(Operation operation, List<String> appareils) -> Messages.t("conseil.maintenant",
                    Libelles.operation(operation),
                    appareils.stream().map(Libelles::cite).collect(Collectors.joining(", ")));
            case Geste.ChoisirTarif(String tarif) -> Messages.t("conseil.calculerAvec", Libelles.cite(tarif));
        };
    }

    private static void montrer(Region noeud, boolean visible) {
        noeud.setVisible(visible);
        noeud.setManaged(visible);
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne le conseil affiché.
     *
     * @return le conseil
     */
    public Recommandation getConseil() {
        return conseil;
    }

    /**
     * Retourne le bouton qui applique le conseil (caché s'il n'y a pas de geste).
     *
     * @return le bouton
     */
    public Button getBoutonGeste() {
        return boutonGeste;
    }
}
