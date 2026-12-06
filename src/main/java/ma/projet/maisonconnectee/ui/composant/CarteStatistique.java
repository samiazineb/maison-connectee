package ma.projet.maisonconnectee.ui.composant;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Carte d'indicateur du tableau de bord : un symbole, une grande valeur, un libellé et une
 * ligne de précision, comme dans la maquette (T3.3).
 *
 * <p>Composant <b>réutilisable</b> : les quatre indicateurs du tableau de bord sont quatre
 * instances de cette même classe, avec une couleur différente.
 */
public class CarteStatistique extends VBox {

    private final Label valeur = new Label();
    private final Label precision = new Label();

    /**
     * Crée une carte d'indicateur.
     *
     * @param symbole  symbole affiché dans la pastille, par exemple {@code "⚡"}
     * @param libelle  ce que mesure l'indicateur, par exemple {@code "Consommation actuelle"}
     * @param couleur  couleur de la pastille : {@code violet}, {@code cyan}, {@code vert} ou
     *                 {@code orange} (classe CSS {@code pastille-<couleur>})
     */
    public CarteStatistique(String symbole, String libelle, String couleur) {
        getStyleClass().add("carte-statistique");
        Label pastille = new Label(symbole);
        pastille.getStyleClass().addAll("pastille", "pastille-" + couleur);
        valeur.getStyleClass().add("valeur-statistique");
        Label nom = new Label(libelle);
        nom.getStyleClass().add("libelle-statistique");
        precision.getStyleClass().add("precision-statistique");
        getChildren().addAll(pastille, valeur, nom, precision);
    }

    /**
     * Met à jour la carte.
     *
     * @param texteValeur    la valeur principale, par exemple {@code "1.2 kW"}
     * @param textePrecision la ligne de précision, par exemple {@code "≈ 1.44 MAD / heure"}
     */
    public void afficher(String texteValeur, String textePrecision) {
        valeur.setText(texteValeur);
        precision.setText(textePrecision);
    }

    /**
     * Retourne la valeur affichée (utile pour les tests).
     *
     * @return le texte de la valeur
     */
    public String getValeur() {
        return valeur.getText();
    }
}
