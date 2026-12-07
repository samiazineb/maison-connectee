package ma.projet.maisonconnectee.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.consommation.BilanCout;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import ma.projet.maisonconnectee.ui.composant.CarteStatistique;
import ma.projet.maisonconnectee.ui.composant.Icones;
import ma.projet.maisonconnectee.ui.composant.Interrupteur;
import ma.projet.maisonconnectee.ui.modele.AppareilVM;
import ma.projet.maisonconnectee.ui.modele.IndicateursMaison;

/**
 * Contrôleur du tableau de bord (T3.3).
 *
 * <p>Il affiche quatre indicateurs en direct (appareils allumés, consommation, température
 * moyenne, coût), la liste des appareils allumés avec un interrupteur pour les éteindre, et la
 * consommation de chaque pièce. Il se met à jour à chaque battement de l'horloge, et chaque
 * fois qu'on revient sur l'écran ({@link EcranRafraichissable}).
 */
public class ControleurTableauDeBord implements EcranRafraichissable {

    private final ContexteApplication contexte;
    private final IndicateursMaison indicateurs;
    // Le coût suit le tarif choisi dans l'écran « Consommation » (phase 7).

    private final CarteStatistique carteAllumes = new CarteStatistique("💡", Messages.t("tableau.allumes"), "violet");
    private final CarteStatistique carteConso = new CarteStatistique("⚡", Messages.t("tableau.consoActuelle"), "cyan");
    private final CarteStatistique carteTemperature = new CarteStatistique("🌡", Messages.t("tableau.temperature"), "vert");
    private final CarteStatistique carteCout = new CarteStatistique("💰", Messages.t("tableau.cout"), "orange");

    // Appareils actuellement listés dans « Appareils allumés » (pour ne reconstruire la liste
    // que si elle change).
    private List<Appareil> allumesAffiches = List.of();
    private final List<AppareilVM> vmAllumes = new ArrayList<>();

    @FXML
    private HBox statistiques;
    @FXML
    private VBox listeAllumes;
    @FXML
    private VBox listeConsommation;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurTableauDeBord(ContexteApplication contexte) {
        this.contexte = contexte;
        this.indicateurs = new IndicateursMaison(contexte.getMaison());
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        for (CarteStatistique carte : List.of(carteAllumes, carteConso, carteTemperature, carteCout)) {
            HBox.setHgrow(carte, Priority.ALWAYS);
            carte.setMaxWidth(Double.MAX_VALUE);
            statistiques.getChildren().add(carte);
        }
        rafraichir();
        contexte.getBusEcrans().abonner(TicTacEvenement.class, e -> Platform.runLater(this::rafraichir));
    }

    /** Recalcule tous les indicateurs et met l'écran à jour. */
    @Override
    public void rafraichir() {
        afficherStatistiques();
        afficherAllumes();
        afficherConsommationParPiece();
    }

    private void afficherStatistiques() {
        carteAllumes.afficher(String.valueOf(indicateurs.nombreAllumes()),
                Messages.t("tableau.surPilotables", indicateurs.nombrePilotables()));

        double watts = indicateurs.puissanceActuelle();
        carteConso.afficher(formaterPuissance(watts),
                Messages.t("tableau.parHeure", String.format(Locale.ROOT, "%.2f",
                        watts / 1000 * contexte.getTarif().prixKwh(contexte.getHorloge().maintenant()))));

        OptionalDouble temperature = indicateurs.temperatureMoyenne();
        if (temperature.isPresent()) {
            carteTemperature.afficher(String.format(Locale.ROOT, "%.1f °C", temperature.getAsDouble()),
                    IndicateursMaison.confort(temperature.getAsDouble()));
        } else {
            carteTemperature.afficher("—", Messages.t("tableau.sansCapteur"));
        }

        Tarif tarif = contexte.getTarif();
        // Tout l'historique, jusqu'à maintenant compris
        BilanCout bilan = contexte.getHistorique().bilan(contexte.getHistorique().getOrigine(),
                contexte.getHorloge().maintenant().plusSeconds(1), tarif);
        carteCout.afficher(String.format(Locale.ROOT, "%.2f MAD", bilan.cout()),
                String.format(Locale.ROOT, "%.3f kWh · %s", bilan.energie(),
                        Libelles.tarif(tarif).toLowerCase(Messages.locale())));
    }

    private void afficherAllumes() {
        List<Appareil> allumes = indicateurs.appareilsAllumes();
        if (allumes.equals(allumesAffiches)) {
            vmAllumes.forEach(AppareilVM::rafraichir); // même liste : on met juste à jour
            return;
        }
        allumesAffiches = allumes;
        vmAllumes.clear();
        listeAllumes.getChildren().clear();
        if (allumes.isEmpty()) {
            Label vide = new Label(Messages.t("tableau.toutEteint"));
            vide.getStyleClass().add("texte-secondaire");
            listeAllumes.getChildren().add(vide);
            return;
        }
        for (Appareil appareil : allumes) {
            listeAllumes.getChildren().add(ligneAppareil(appareil));
        }
    }

    private HBox ligneAppareil(Appareil appareil) {
        AppareilVM vm = new AppareilVM(appareil);
        vmAllumes.add(vm);

        Label icone = new Label(Icones.de(appareil.getType()));
        icone.getStyleClass().add("icone-appareil");
        Label nom = new Label(appareil.getNom());
        nom.getStyleClass().add("nom-appareil");
        Label piece = new Label(appareil.getPiece().map(Piece::getNom).orElse(Messages.t("commun.sansPiece")));
        piece.getStyleClass().add("details-appareil");
        VBox textes = new VBox(2, nom, piece);
        HBox.setHgrow(textes, Priority.ALWAYS);
        Label puissance = new Label();
        puissance.getStyleClass().add("details-appareil");
        puissance.textProperty().bind(vm.puissanceProperty());

        Interrupteur interrupteur = new Interrupteur();
        interrupteur.selectionneProperty().bindBidirectional(vm.allumeProperty());
        // Éteindre depuis le tableau de bord retire l'appareil de la liste (après le clic).
        vm.allumeProperty().addListener((obs, ancien, allume) -> Platform.runLater(this::rafraichir));

        HBox ligne = new HBox(12, icone, textes, puissance, interrupteur);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.getStyleClass().add("ligne-appareil");
        return ligne;
    }

    private void afficherConsommationParPiece() {
        Map<Piece, Double> parPiece = indicateurs.puissanceParPiece();
        double maximum = parPiece.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        listeConsommation.getChildren().clear();
        parPiece.forEach((piece, watts) -> {
            Label nom = new Label(piece.getNom());
            nom.getStyleClass().add("libelle-reglage");
            nom.setMinWidth(130);
            ProgressBar barre = new ProgressBar(maximum > 0 ? watts / maximum : 0);
            barre.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(barre, Priority.ALWAYS);
            Label valeur = new Label(formaterPuissance(watts));
            valeur.getStyleClass().add("valeur-reglage");
            valeur.setMinWidth(70);
            HBox ligne = new HBox(10, nom, barre, valeur);
            ligne.setAlignment(Pos.CENTER_LEFT);
            listeConsommation.getChildren().add(ligne);
        });
    }

    private static String formaterPuissance(double watts) {
        return watts >= 1000
                ? String.format(Locale.ROOT, "%.2f kW", watts / 1000)
                : String.format(Locale.ROOT, "%.0f W", watts);
    }

    // ----- Accès pour les tests -----

    /** @return la carte « Appareils allumés » */
    public CarteStatistique getCarteAllumes() {
        return carteAllumes;
    }

    /** @return la carte « Consommation actuelle » */
    public CarteStatistique getCarteConso() {
        return carteConso;
    }

    /** @return la carte « Température moyenne » */
    public CarteStatistique getCarteTemperature() {
        return carteTemperature;
    }

    /** @return la carte « Coût depuis le début » */
    public CarteStatistique getCarteCout() {
        return carteCout;
    }
}
