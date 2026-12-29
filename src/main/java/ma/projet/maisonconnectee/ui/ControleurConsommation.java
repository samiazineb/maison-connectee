package ma.projet.maisonconnectee.ui;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.consommation.BilanCout;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Periode;
import ma.projet.maisonconnectee.export.ExportCsv;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.consommation.TarifHeuresCreuses;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import ma.projet.maisonconnectee.ui.composant.CarteStatistique;

/**
 * Contrôleur de l'écran « Consommation » (phase 7).
 *
 * <p>Il lit l'{@link HistoriqueConsommation} sur la période choisie et affiche : quatre
 * indicateurs (énergie, coût, puissance moyenne, part des heures creuses), la courbe de
 * consommation (T7.2), la répartition par pièce et les appareils les plus gourmands (T7.3),
 * et le détail du calcul du coût (T7.4, T7.5).
 *
 * <p>Les graphiques sont mis à jour à chaque battement de l'horloge, mais seulement quand
 * l'écran est affiché : inutile de redessiner un écran caché.
 */
public class ControleurConsommation implements EcranRafraichissable {

    private static final int NOMBRE_BARRES = 8;
    private static final double PART_MINIMALE = 0.02; // en dessous de 2 %, une pièce va dans « Autres »
    private final String libelleAutres = Messages.t("conso.autres");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter JOUR_HEURE = DateTimeFormatter.ofPattern("dd/MM HH'h'");

    private final ContexteApplication contexte;
    private final HistoriqueConsommation historique;
    private Periode periode = Periode.AUJOURDHUI;

    private final CarteStatistique carteEnergie = new CarteStatistique("⚡", Messages.t("conso.energie"), "cyan");
    private final CarteStatistique carteCout = new CarteStatistique("💰", Messages.t("conso.cout"), "orange");
    private final CarteStatistique cartePuissance = new CarteStatistique("📈", Messages.t("conso.puissance"), "violet");
    private final CarteStatistique carteCreuses = new CarteStatistique("🌙", Messages.t("conso.creuses"), "vert");

    private final NumberAxis axeTemps = new NumberAxis();
    private final NumberAxis axePuissance = new NumberAxis();
    private final LineChart<Number, Number> courbe = new LineChart<>(axeTemps, axePuissance);
    private final XYChart.Series<Number, Number> serieCourbe = new XYChart.Series<>();
    private PieChart camembert;
    private final NumberAxis axeEnergie = new NumberAxis();
    private final CategoryAxis axeAppareils = new CategoryAxis();
    private final BarChart<Number, String> barres = new BarChart<>(axeEnergie, axeAppareils);
    private final XYChart.Series<Number, String> serieBarres = new XYChart.Series<>();
    private final Map<Periode, ToggleButton> boutons = new EnumMap<>(Periode.class);
    // Une part du camembert par pièce, dans l'ordre d'affichage
    private final Map<String, PieChart.Data> partsCamembert = new LinkedHashMap<>();
    private final Label messageVide = new Label(Messages.t("conso.vide"));

    // Pour convertir l'axe des X (minutes depuis le début de la période) en heure lisible
    private LocalDateTime debutAxe;
    private DateTimeFormatter formatAxe = HEURE;

    @FXML
    private HBox boutonsPeriode;
    @FXML
    private Label messageExport;
    @FXML
    private ComboBox<Tarif> choixTarif;
    @FXML
    private HBox statistiques;
    @FXML
    private StackPane zoneCourbe;
    @FXML
    private Label sousTitreCourbe;
    @FXML
    private StackPane zoneCamembert;
    @FXML
    private StackPane zoneBarres;
    @FXML
    private VBox detailCout;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurConsommation(ContexteApplication contexte) {
        this.contexte = contexte;
        this.historique = contexte.getHistorique();
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        creerSelecteurPeriode();
        choixTarif.getItems().setAll(contexte.getTarifs());
        choixTarif.setConverter(Libelles.convertisseur(Libelles::tarif));
        choixTarif.setValue(contexte.getTarif());
        choixTarif.valueProperty().addListener((obs, ancien, tarif) -> {
            if (tarif != null) {
                contexte.setTarif(tarif);
                rafraichir();
            }
        });

        for (CarteStatistique carte : List.of(carteEnergie, carteCout, cartePuissance, carteCreuses)) {
            HBox.setHgrow(carte, Priority.ALWAYS);
            carte.setMaxWidth(Double.MAX_VALUE);
            statistiques.getChildren().add(carte);
        }
        creerGraphiques();
        rafraichir();
        contexte.getBusEcrans().abonner(TicTacEvenement.class, e -> Platform.runLater(() -> {
            if (zoneCourbe.getScene() != null) { // écran affiché
                rafraichir();
            }
        }));
    }

    // Une rangée de boutons : un seul sélectionné à la fois (ToggleGroup).
    private void creerSelecteurPeriode() {
        ToggleGroup groupe = new ToggleGroup();
        for (Periode p : Periode.values()) {
            ToggleButton bouton = new ToggleButton(Libelles.periode(p));
            bouton.getStyleClass().add("bouton-periode");
            bouton.setToggleGroup(groupe);
            bouton.setUserData(p);
            boutons.put(p, bouton);
            boutonsPeriode.getChildren().add(bouton);
        }
        boutons.get(periode).setSelected(true);
        groupe.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null) {
                ancien.setSelected(true); // on ne peut pas tout désélectionner
                return;
            }
            choisirPeriode((Periode) nouveau.getUserData());
        });
    }

    private void creerGraphiques() {
        // Courbe (T7.2) : l'axe X compte les minutes depuis le début de la période.
        courbe.getData().add(serieCourbe);
        courbe.setAnimated(false);
        courbe.setCreateSymbols(false);
        courbe.setLegendVisible(false);
        courbe.setPrefHeight(260);
        axeTemps.setAutoRanging(false);
        axeTemps.setMinorTickVisible(false);
        axeTemps.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number minutes) {
                return debutAxe == null ? "" : debutAxe.plusMinutes(minutes.longValue()).format(formatAxe);
            }

            @Override
            public Number fromString(String texte) {
                return 0;
            }
        });
        axePuissance.setLabel("kW");
        axePuissance.setForceZeroInRange(true);
        axePuissance.setMinorTickVisible(false);
        messageVide.getStyleClass().add("texte-secondaire");
        zoneCourbe.getChildren().addAll(courbe, messageVide);

        // Camembert par pièce (T7.3) : (re)créé par afficherCamembert, voir nouveauCamembert().
        camembert = nouveauCamembert();
        zoneCamembert.getChildren().add(camembert);

        // Barres par appareil (T7.3) : horizontales, les noms se lisent mieux.
        barres.getData().add(serieBarres);
        barres.setAnimated(false);
        barres.setLegendVisible(false);
        barres.setPrefHeight(300);
        barres.setCategoryGap(8);
        axeEnergie.setLabel("kWh");
        axeEnergie.setSide(Side.BOTTOM);
        axeEnergie.setMinorTickVisible(false);
        zoneBarres.getChildren().add(barres);
    }

    /**
     * Change la période affichée.
     *
     * @param nouvelle la période
     */
    public void choisirPeriode(Periode nouvelle) {
        periode = nouvelle;
        boutons.get(nouvelle).setSelected(true);
        rafraichir();
    }

    // Période réellement couverte : de son début (ou du début de l'historique) à maintenant.
    private LocalDateTime debutEffectif(LocalDateTime fin) {
        LocalDateTime debut = periode.debut(fin);
        return debut.isBefore(historique.getOrigine()) ? historique.getOrigine() : debut;
    }

    /** Bouton « Exporter en CSV » : l'historique de la période choisie, avec les coûts. */
    @FXML
    private void exporterCsv() {
        LocalDateTime fin = contexte.getHorloge().maintenant();
        String csv = ExportCsv.consommation(historique, debutEffectif(fin), fin.plusSeconds(1), contexte.getTarif());
        EnregistreurCsv.enregistrer(messageExport, "consommation-" + periode.name().toLowerCase(java.util.Locale.ROOT)
                + ".csv", csv).ifPresent(texte -> {
                    messageExport.setText(texte);
                    messageExport.setManaged(true);
                    messageExport.setVisible(true);
                });
    }

    /** Relit l'historique et redessine tout l'écran. */
    @Override
    public void rafraichir() {
        if (choixTarif.getValue() != contexte.getTarif()) {
            // Le tarif a été changé ailleurs (conseil de l'écran « Analyses IA ») : la liste suit,
            // et son écouteur rappelle rafraichir().
            choixTarif.setValue(contexte.getTarif());
            return;
        }
        LocalDateTime fin = contexte.getHorloge().maintenant();
        LocalDateTime debut = periode.debut(fin);
        if (debut.isBefore(historique.getOrigine())) {
            debut = historique.getOrigine(); // pas d'historique avant le démarrage
        }
        Tarif tarif = contexte.getTarif();
        // fin + 1 s : le créneau qui commence pile à « fin » est compris
        BilanCout bilan = historique.bilan(debut, fin.plusSeconds(1), tarif);
        afficherIndicateurs(bilan, tarif, debut, fin);
        afficherCourbe(debut, fin);
        afficherCamembert(historique.parPiece(debut, fin.plusSeconds(1)), bilan.energie());
        afficherBarres(historique.parAppareil(debut, fin.plusSeconds(1)));
        afficherDetailCout(bilan, tarif);
    }

    private void afficherIndicateurs(BilanCout bilan, Tarif tarif, LocalDateTime debut, LocalDateTime fin) {
        double heures = Duration.between(debut, fin).toSeconds() / 3600.0;
        carteEnergie.afficher(String.format(Locale.ROOT, "%.3f kWh", bilan.energie()),
                Messages.t("conso.depuis", Libelles.periode(periode), debut.format(debut.toLocalDate().equals(fin.toLocalDate())
                        ? HEURE : JOUR_HEURE)));
        carteCout.afficher(String.format(Locale.ROOT, "%.2f MAD", bilan.cout()), Libelles.tarif(tarif));
        cartePuissance.afficher(formaterPuissance(heures > 0 ? bilan.energie() / heures * 1000 : 0),
                Messages.t("conso.surHeures", String.format(Locale.ROOT, "%.1f", heures)));
        if (tarif instanceof TarifHeuresCreuses) {
            carteCreuses.afficher(String.format(Locale.ROOT, "%.0f %%", bilan.partCreuses() * 100),
                    Messages.t("conso.prixReduit"));
        } else {
            carteCreuses.afficher("—", Messages.t("conso.pasDeCreuses"));
        }
    }

    // T7.2 : puissance moyenne de la maison sur chaque pas de temps.
    private void afficherCourbe(LocalDateTime debut, LocalDateTime fin) {
        Duration etendue = Duration.between(debut, fin);
        Duration pas = HistoriqueConsommation.pasPour(etendue);
        NavigableMap<LocalDateTime, Double> points = historique.courbe(debut, fin, pas);
        debutAxe = HistoriqueConsommation.debutCreneau(debut);
        formatAxe = etendue.toHours() >= 24 ? JOUR_HEURE : HEURE;

        List<XYChart.Data<Number, Number>> donnees = new ArrayList<>();
        points.forEach((t, kw) -> donnees.add(new XYChart.Data<>(Duration.between(debutAxe, t).toMinutes(), kw)));
        serieCourbe.getData().setAll(donnees);

        double minutes = Math.max(5, Duration.between(debutAxe, fin).toMinutes());
        axeTemps.setLowerBound(0);
        axeTemps.setUpperBound(minutes);
        axeTemps.setTickUnit(graduation(minutes));
        sousTitreCourbe.setText(Messages.t("conso.parTranche", formaterDuree(pas)));
        boolean vide = points.values().stream().allMatch(kw -> kw == 0);
        messageVide.setVisible(vide);
    }

    // Environ 8 graduations, sur des valeurs rondes (5 min, 15 min, 1 h, 6 h, 1 jour...).
    private static double graduation(double minutes) {
        for (int g : new int[] {5, 10, 15, 30, 60, 120, 180, 360, 720, 1440}) {
            if (minutes / g <= 8) {
                return g;
            }
        }
        return 2880;
    }

    // T7.3 : on met à jour les parts existantes plutôt que de tout recréer (pas de clignotement).
    private void afficherCamembert(Map<String, Double> consommationParPiece, double total) {
        // Les pièces qui ne consomment presque rien (veille des capteurs) sont regroupées :
        // sinon leurs étiquettes « 0 % » se chevauchent.
        Map<String, Double> parPiece = new LinkedHashMap<>();
        double autres = 0;
        for (Map.Entry<String, Double> e : consommationParPiece.entrySet()) {
            if (e.getValue() >= total * PART_MINIMALE) {
                parPiece.put(e.getKey(), e.getValue());
            } else {
                autres += e.getValue();
            }
        }
        if (autres > 0) {
            parPiece.put(libelleAutres, autres);
        }
        if (!partsCamembert.keySet().equals(parPiece.keySet())) {
            partsCamembert.clear();
            parPiece.forEach((piece, kwh) -> partsCamembert.put(piece, new PieChart.Data(piece, kwh)));
            // JavaFX place mal les étiquettes quand on remplace les parts d'un camembert
            // existant : on en crée un neuf dès que la liste des pièces change.
            camembert = nouveauCamembert();
            camembert.getData().setAll(partsCamembert.values());
            zoneCamembert.getChildren().setAll(camembert);
        }
        partsCamembert.forEach((piece, part) -> {
            double kwh = parPiece.get(piece);
            part.setPieValue(kwh);
            part.setName(String.format(Locale.ROOT, "%s %.0f %%", piece, total > 0 ? kwh / total * 100 : 0));
        });
    }

    private static PieChart nouveauCamembert() {
        PieChart pie = new PieChart();
        pie.setAnimated(false);
        pie.setLegendVisible(false);
        pie.setLabelsVisible(true);
        pie.setLabelLineLength(12);
        pie.setStartAngle(90);
        pie.setPrefHeight(300);
        return pie;
    }

    private void afficherBarres(Map<Appareil, Double> parAppareil) {
        List<XYChart.Data<Number, String>> donnees = new ArrayList<>();
        parAppareil.entrySet().stream().limit(NOMBRE_BARRES)
                .forEach(e -> donnees.add(new XYChart.Data<>(e.getValue(), e.getKey().getNom())));
        Collections.reverse(donnees); // le plus gourmand en haut
        serieBarres.getData().setAll(donnees);
    }

    // T7.4 / T7.5 : le calcul du coût, ligne par ligne, pour qu'on puisse le vérifier.
    private void afficherDetailCout(BilanCout bilan, Tarif tarif) {
        detailCout.getChildren().clear();
        if (tarif instanceof TarifHeuresCreuses hc) {
            detailCout.getChildren().addAll(
                    ligneCout("☀  " + Messages.t("conso.pleines"), bilan.energiePleines(), hc.prixPleines(), bilan.coutPleines()),
                    ligneCout("🌙  " + Messages.t("conso.creusesDe", hc.debutCreuses().getHour(), hc.finCreuses().getHour()),
                            bilan.energieCreuses(), hc.prixCreuses(), bilan.coutCreuses()));
            double economie = bilan.energieCreuses() * (hc.prixPleines() - hc.prixCreuses());
            detailCout.getChildren().add(ligneTotal(bilan.cout(), Messages.t("conso.economie",
                    String.format(Locale.ROOT, "%.2f", economie))));
        } else {
            double prix = tarif.prixKwh(contexte.getHorloge().maintenant());
            detailCout.getChildren().addAll(
                    ligneCout("⚡  " + Messages.t("conso.toutePeriode"), bilan.energie(), prix, bilan.cout()),
                    ligneTotal(bilan.cout(), Messages.t("conso.comparer")));
        }
    }

    private static HBox ligneCout(String libelle, double kwh, double prix, double cout) {
        Label nom = new Label(libelle);
        Label calcul = new Label(String.format(Locale.ROOT, "%.3f kWh × %.2f MAD/kWh", kwh, prix));
        calcul.getStyleClass().add("texte-secondaire");
        Label montant = new Label(String.format(Locale.ROOT, "= %.2f MAD", cout));
        montant.getStyleClass().add("montant-cout");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox ligne = new HBox(14, nom, espace, calcul, montant);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.getStyleClass().add("ligne-appareil");
        return ligne;
    }

    private static HBox ligneTotal(double cout, String remarque) {
        Label note = new Label(remarque);
        note.getStyleClass().add("texte-secondaire");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label total = new Label(Messages.t("conso.total", String.format(Locale.ROOT, "%.2f", cout)));
        total.getStyleClass().add("total-cout");
        HBox ligne = new HBox(14, note, espace, total);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.getStyleClass().add("ligne-total");
        return ligne;
    }

    private static String formaterPuissance(double watts) {
        return watts >= 1000 ? String.format(Locale.ROOT, "%.2f kW", watts / 1000)
                : String.format(Locale.ROOT, "%.0f W", watts);
    }

    private static String formaterDuree(Duration d) {
        if (d.toDays() >= 1) {
            return Messages.t("conso.jours", d.toDays());
        }
        return d.toHours() >= 1 ? Messages.t("duree.heures", d.toHours()) : Messages.t("duree.minutes", d.toMinutes());
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne la courbe de consommation.
     *
     * @return le graphique courbe
     */
    public LineChart<Number, Number> getCourbe() {
        return courbe;
    }

    /**
     * Retourne le camembert par pièce.
     *
     * @return le graphique camembert
     */
    public PieChart getCamembert() {
        return camembert;
    }

    /**
     * Retourne le graphique en barres par appareil.
     *
     * @return le graphique en barres
     */
    public BarChart<Number, String> getBarres() {
        return barres;
    }

    /**
     * Retourne la carte du coût estimé.
     *
     * @return la carte
     */
    public CarteStatistique getCarteCout() {
        return carteCout;
    }

    /**
     * Retourne la carte de l'énergie consommée.
     *
     * @return la carte
     */
    public CarteStatistique getCarteEnergie() {
        return carteEnergie;
    }

    /**
     * Retourne la liste de choix du tarif.
     *
     * @return la liste déroulante
     */
    public ComboBox<Tarif> getChoixTarif() {
        return choixTarif;
    }
}
