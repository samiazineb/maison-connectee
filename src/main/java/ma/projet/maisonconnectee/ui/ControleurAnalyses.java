package ma.projet.maisonconnectee.ui;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.util.StringConverter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Anomalie;
import ma.projet.maisonconnectee.ia.DetecteurAnomalie;
import ma.projet.maisonconnectee.ia.Formats;
import ma.projet.maisonconnectee.ia.ModeleIA;
import ma.projet.maisonconnectee.ia.Predicteur;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;
import ma.projet.maisonconnectee.ia.SerieTemporelle;
import ma.projet.maisonconnectee.ia.ServiceIA;
import ma.projet.maisonconnectee.ia.ServiceIA.ComparaisonModele;
import ma.projet.maisonconnectee.ia.ServiceIA.Episode;
import ma.projet.maisonconnectee.ia.ServiceIA.Prevision;
import ma.projet.maisonconnectee.ia.ServiceIA.VerificationDetection;
import ma.projet.maisonconnectee.ia.habitude.SuggestionRegle;
import ma.projet.maisonconnectee.ia.prediction.Metriques;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;
import ma.projet.maisonconnectee.ui.composant.CarteConseil;
import ma.projet.maisonconnectee.ui.composant.CarteStatistique;
import ma.projet.maisonconnectee.ui.composant.CarteSuggestion;

/**
 * Contrôleur de l'écran « Analyses IA » (phase 8).
 *
 * <p>Il interroge la façade {@link ServiceIA} et affiche :
 * <ul>
 *   <li>la prévision de la consommation de demain et l'erreur du modèle (T8.4), avec la précision
 *       de chaque modèle ;</li>
 *   <li>les anomalies des 7 derniers jours et leurs causes probables (T8.3), et un bouton qui
 *       vérifie la détection avec un pic simulé ;</li>
 *   <li>les conseils d'économie (T8.2), avec un bouton pour les appliquer tout de suite ;</li>
 *   <li>les règles suggérées d'après les habitudes (T8.5), à créer en un clic.</li>
 * </ul>
 * Les deux listes déroulantes changent de modèle à la volée : ce sont des stratégies (T8.1).
 *
 * <p>Quand l'écran est affiché, il se met à jour à chaque battement de l'horloge. La prévision,
 * les anomalies et les suggestions travaillent sur des heures <b>complètes</b> : on ne les
 * recalcule que lorsqu'une nouvelle heure est terminée. Les conseils, qui dépendent de l'état des
 * appareils, sont recalculés à chaque battement.
 */
public class ControleurAnalyses implements EcranRafraichissable {

    private static final Logger log = LoggerFactory.getLogger(ControleurAnalyses.class);
    private static final DateTimeFormatter JOUR_HEURE = DateTimeFormatter.ofPattern("dd/MM HH'h'");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH'h'");
    private static final DateTimeFormatter JOUR_COURT = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH);
    private static final int HEURES_PASSEES = 48;
    private static final String SUCCES = "message-succes";
    private static final String ALERTE = "message-alerte";
    private static final String INFO = "message-info";
    private static final String ACCELERER =
            "Astuce : accélérez le temps (bouton ⏩, jusqu'à ×3600 = une heure par seconde) pour remplir l'historique plus vite.";

    private final ContexteApplication contexte;
    private final ServiceIA ia;
    private final HistoriqueConsommation historique;

    private final CarteStatistique cartePrevision = new CarteStatistique("📅", "Prévision pour demain", "violet");
    private final CarteStatistique carteErreur = new CarteStatistique("🎯", "Erreur moyenne (MAE)", "cyan");
    private final CarteStatistique carteAnomalies = new CarteStatistique("⚠", "Anomalies sur 7 jours", "orange");
    private final CarteStatistique carteEconomies = new CarteStatistique("🌱", "Économies possibles", "vert");

    private final NumberAxis axeTemps = new NumberAxis();
    private final NumberAxis axeEnergie = new NumberAxis();
    private final LineChart<Number, Number> graphique = new LineChart<>(axeTemps, axeEnergie);
    private final XYChart.Series<Number, Number> serieReelle = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> seriePrevue = new XYChart.Series<>();
    private LocalDateTime debutAxe; // l'axe des X compte les heures depuis cet instant

    private final Map<String, CarteConseil> cartesConseils = new LinkedHashMap<>();
    private final Map<String, CarteSuggestion> cartesSuggestions = new LinkedHashMap<>();
    private final Set<String> suggestionsIgnorees = new HashSet<>();
    private LocalDateTime derniereHeureAnalysee;
    private List<Episode> episodesAffiches;
    private Predicteur modeleUtilise;

    @FXML
    private ComboBox<Predicteur> choixPredicteur;
    @FXML
    private ComboBox<DetecteurAnomalie> choixDetecteur;
    @FXML
    private HBox statistiques;
    @FXML
    private Label sousTitrePrevision;
    @FXML
    private Label messagePrevision;
    @FXML
    private StackPane zonePrevision;
    @FXML
    private HBox legendePrevision;
    @FXML
    private VBox listeModeles;
    @FXML
    private Button boutonVerifier;
    @FXML
    private Label descriptionDetecteur;
    @FXML
    private Label resultatVerification;
    @FXML
    private VBox listeAnomalies;
    @FXML
    private Label resumeConseils;
    @FXML
    private Label messageConseils;
    @FXML
    private VBox listeConseils;
    @FXML
    private Label messageSuggestions;
    @FXML
    private VBox listeSuggestions;

    /**
     * Appelé par {@link ChargeurVue}, qui fournit le contexte.
     *
     * @param contexte le contexte partagé de l'application
     */
    public ControleurAnalyses(ContexteApplication contexte) {
        this.contexte = contexte;
        this.ia = contexte.getIA();
        this.historique = contexte.getHistorique();
    }

    /** Appelée automatiquement par JavaFX une fois le FXML chargé. */
    @FXML
    private void initialize() {
        configurerChoix();
        for (CarteStatistique carte : List.of(cartePrevision, carteErreur, carteAnomalies, carteEconomies)) {
            // Largeur préférée nulle : les quatre cartes se partagent la place à parts égales.
            carte.setPrefWidth(0);
            HBox.setHgrow(carte, Priority.ALWAYS);
            carte.setMaxWidth(Double.MAX_VALUE);
            statistiques.getChildren().add(carte);
        }
        creerGraphique();
        boutonVerifier.setOnAction(e -> verifierDetection());
        boutonVerifier.setTooltip(new Tooltip("Ajoute un pic de " + Formats.kwh(ServiceIA.PIC_DE_VERIFICATION_KWH)
                + " à la dernière heure, sur une copie des données, et regarde si le détecteur le signale."));
        for (Label message : List.of(messagePrevision, resultatVerification, messageConseils, messageSuggestions)) {
            montrer(message, false);
        }
        rafraichir();
        // Les battements arrivent sur le fil de l'horloge : on revient sur le fil JavaFX pour afficher.
        contexte.getBus().abonner(TicTacEvenement.class, e -> Platform.runLater(() -> {
            if (statistiques.getScene() != null) { // écran affiché
                actualiser(false);
            }
        }));
    }

    // Les listes déroulantes des modèles : changer de modèle, c'est changer de stratégie (T8.1).
    private void configurerChoix() {
        choixPredicteur.setConverter(new NomDuModele<>());
        choixPredicteur.getItems().setAll(ia.getPredicteurs());
        choixPredicteur.setValue(ia.getPredicteur());
        choixPredicteur.valueProperty().addListener((obs, ancien, modele) -> {
            if (modele != null) {
                ia.setPredicteur(modele);
                LocalDateTime maintenant = maintenant();
                afficherPrevision(maintenant);
                afficherModeles(maintenant);
            }
        });
        choixDetecteur.setConverter(new NomDuModele<>());
        choixDetecteur.getItems().setAll(ia.getDetecteurs());
        choixDetecteur.setValue(ia.getDetecteur());
        choixDetecteur.valueProperty().addListener((obs, ancien, detecteur) -> {
            if (detecteur != null) {
                ia.setDetecteur(detecteur);
                montrer(resultatVerification, false);
                afficherAnomalies(maintenant());
            }
        });
    }

    // Affiche le nom d'un modèle dans une liste déroulante.
    private static final class NomDuModele<M extends ModeleIA> extends StringConverter<M> {
        @Override
        public String toString(M modele) {
            return modele == null ? "" : modele.getNom();
        }

        @Override
        public M fromString(String texte) {
            return null; // liste non modifiable au clavier
        }
    }

    private void creerGraphique() {
        graphique.getData().add(serieReelle);
        graphique.getData().add(seriePrevue);
        graphique.getStyleClass().add("graphique-prevision");
        graphique.setAnimated(false);
        graphique.setCreateSymbols(false);
        graphique.setLegendVisible(false);
        graphique.setPrefHeight(280);
        axeTemps.setAutoRanging(false);
        axeTemps.setMinorTickVisible(false);
        axeTemps.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number heures) {
                return debutAxe == null ? "" : debutAxe.plusHours(Math.round(heures.doubleValue())).format(JOUR_HEURE);
            }

            @Override
            public Number fromString(String texte) {
                return 0;
            }
        });
        axeEnergie.setLabel("kWh par heure");
        axeEnergie.setForceZeroInRange(true);
        axeEnergie.setMinorTickVisible(false);
        zonePrevision.getChildren().add(graphique);
        legendePrevision.getChildren().addAll(
                elementLegende("trait-reel", "Consommation réelle"),
                elementLegende("trait-prevu", "Prévision jusqu'à la fin de demain"));
    }

    private static HBox elementLegende(String style, String texte) {
        Line trait = new Line(0, 0, 26, 0);
        trait.getStyleClass().addAll("trait-legende", style);
        HBox element = new HBox(8, trait, new Label(texte));
        element.setAlignment(Pos.CENTER_LEFT);
        element.getStyleClass().add("legende-item");
        return element;
    }

    /** Recalcule toutes les analyses : appelée chaque fois qu'on ouvre l'écran. */
    @Override
    public void rafraichir() {
        actualiser(true);
    }

    private void actualiser(boolean tout) {
        LocalDateTime maintenant = maintenant();
        LocalDateTime heure = maintenant.truncatedTo(ChronoUnit.HOURS);
        if (tout || !heure.equals(derniereHeureAnalysee)) {
            derniereHeureAnalysee = heure;
            montrer(resultatVerification, false); // la vérification portait sur l'heure précédente
            afficherPrevision(maintenant);
            afficherModeles(maintenant);
            afficherAnomalies(maintenant);
            afficherSuggestions(maintenant);
        }
        afficherConseils(maintenant);
    }

    // L'instant analysé : le dernier battement de l'horloge reçu par l'historique.
    private LocalDateTime maintenant() {
        return historique.getDernierInstant();
    }

    // ----- T8.4 : prévision -----

    private void afficherPrevision(LocalDateTime maintenant) {
        Prevision prevision = null;
        SerieTemporelle reel;
        String probleme = null;
        try {
            prevision = ia.prevoir(maintenant, contexte.getTarif());
            reel = prevision.historique();
        } catch (AnalyseImpossibleException e) {
            probleme = e.getMessage();
            reel = ia.serieHoraire(maintenant, ServiceIA.PROFONDEUR);
        } catch (RuntimeException e) {
            log.warn("Prévision impossible", e);
            probleme = "La prévision a échoué : " + e.getMessage();
            reel = ia.serieHoraire(maintenant, ServiceIA.PROFONDEUR);
        }
        modeleUtilise = prevision == null ? null : prevision.modeleUtilise();

        if (prevision == null) {
            cartePrevision.afficher("—", "il faut 24 h d'historique");
            carteErreur.afficher("—", "il faut 48 h d'historique");
            sousTitrePrevision.setText(ia.getPredicteur().getNom() + " : " + ia.getPredicteur().decrire());
            afficherMessage(messagePrevision, probleme + " " + ACCELERER, INFO);
        } else {
            cartePrevision.afficher(Formats.kwh(prevision.energie()),
                    "≈ " + Formats.mad(prevision.cout()) + " · " + prevision.jour().format(JOUR_COURT));
            Metriques erreur = prevision.erreur();
            if (erreur == null) {
                carteErreur.afficher("—", "il faut 48 h d'historique");
                afficherMessage(messagePrevision, prevision.pourquoiPasErreur() + " " + ACCELERER, INFO);
            } else {
                carteErreur.afficher(Formats.kwh(erreur.mae()), "RMSE " + Formats.kwh(erreur.rmse()) + " sur 24 h");
                montrer(messagePrevision, false);
            }
            sousTitrePrevision.setText(texteModele(prevision));
        }
        dessinerPrevision(reel, prevision);
    }

    // Le modèle qui a calculé la prévision, comment il fonctionne, et les heures anormales écartées.
    private static String texteModele(Prevision prevision) {
        Predicteur choisi = prevision.modele();
        Predicteur utilise = prevision.modeleUtilise();
        String texte = "Prévision du " + Formats.jour(prevision.jour().atStartOfDay()) + " : "
                + Formats.kwh(prevision.energie()) + ", ≈ " + Formats.mad(prevision.cout()) + ". ";
        if (choisi == utilise) {
            texte += "Modèle « " + utilise.getNom() + " » : " + utilise.decrire();
        } else if (prevision.erreur() == null) {
            texte += "Modèle automatique : il faut 48 h d'historique pour comparer les modèles ; en attendant, « "
                    + utilise.getNom() + " » est utilisé. " + utilise.decrire();
        } else {
            texte += "Modèle automatique : « " + utilise.getNom() + " » s'est le moins trompé sur la dernière journée. "
                    + utilise.decrire();
        }
        int corrigees = prevision.heuresCorrigees();
        if (corrigees > 0) {
            texte += " " + (corrigees == 1 ? "L'heure anormale a été remplacée" : "Les " + corrigees
                    + " heures anormales ont été remplacées") + " par la consommation habituelle avant l'apprentissage : "
                    + "un accident ne se reproduit pas forcément le lendemain.";
        }
        return texte;
    }

    // Courbe réelle (au moins les 48 dernières heures) puis prévue, jusqu'à la fin de demain.
    private void dessinerPrevision(SerieTemporelle reel, Prevision prevision) {
        if (reel.estVide() && prevision == null) {
            debutAxe = null;
            serieReelle.getData().clear();
            seriePrevue.getData().clear();
            axeTemps.setLowerBound(0);
            axeTemps.setUpperBound(1);
            return;
        }
        LocalDateTime finReel = reel.estVide() ? prevision.prevision().debut() : reel.fin();
        LocalDateTime finAxe = prevision == null ? finReel : prevision.prevision().fin();
        LocalDateTime debutVoulu = finReel.minusHours(HEURES_PASSEES);
        if (!reel.estVide() && reel.debut().isAfter(debutVoulu)) {
            debutVoulu = reel.debut();
        }
        int pas = graduation(Duration.between(debutVoulu, finAxe).toHours());
        // L'axe commence sur une graduation ronde (minuit, midi...) : les étiquettes se lisent mieux.
        debutAxe = debutVoulu.truncatedTo(ChronoUnit.DAYS)
                .plusHours((long) Math.floor(debutVoulu.getHour() / (double) pas) * pas);

        List<XYChart.Data<Number, Number>> reels = new ArrayList<>();
        SerieTemporelle.Point dernier = null;
        for (SerieTemporelle.Point point : reel.points()) {
            if (!point.instant().isBefore(debutAxe)) {
                reels.add(donnee(point));
                dernier = point;
            }
        }
        serieReelle.getData().setAll(reels);
        List<XYChart.Data<Number, Number>> prevus = new ArrayList<>();
        if (prevision != null) {
            if (dernier != null) {
                prevus.add(donnee(dernier)); // relie les deux courbes
            }
            prevision.prevision().points().forEach(point -> prevus.add(donnee(point)));
        }
        seriePrevue.getData().setAll(prevus);
        axeTemps.setLowerBound(0);
        axeTemps.setUpperBound(Math.max(1, Duration.between(debutAxe, finAxe).toHours()));
        axeTemps.setTickUnit(pas);
    }

    private XYChart.Data<Number, Number> donnee(SerieTemporelle.Point point) {
        return new XYChart.Data<>(Duration.between(debutAxe, point.instant()).toHours(), point.valeur());
    }

    // Environ 8 graduations, sur des heures rondes.
    private static int graduation(long heures) {
        for (int pas : new int[] {1, 3, 6, 12}) {
            if (heures / pas <= 9) {
                return pas;
            }
        }
        return 24;
    }

    // Chaque modèle prédit la dernière journée sans l'avoir vue : on compare leurs erreurs.
    private void afficherModeles(LocalDateTime maintenant) {
        listeModeles.getChildren().clear();
        List<ComparaisonModele> lignes;
        try {
            lignes = ia.comparerModeles(maintenant);
        } catch (RuntimeException e) {
            log.warn("Comparaison des modèles impossible", e);
            listeModeles.getChildren().add(texteVide("Comparaison impossible : " + e.getMessage()));
            return;
        }
        Predicteur meilleur = lignes.stream().filter(l -> l.metriques() != null)
                .min(Comparator.comparingDouble(l -> l.metriques().rmse()))
                .map(ComparaisonModele::modele).orElse(null);
        if (meilleur == null) {
            listeModeles.getChildren().add(texteVide("Pour comparer les modèles, il faut au moins 48 h d'historique : "
                    + "chacun prédit la dernière journée sans l'avoir vue, puis on mesure son erreur."));
            return;
        }
        listeModeles.getChildren().add(ligneModele(new VBox(new Label("Modèle")), "MAE", "RMSE", "entete-modeles"));
        for (ComparaisonModele ligne : lignes) {
            Label nom = new Label(ligne.modele().getNom());
            nom.setTooltip(new Tooltip(ligne.modele().decrire()));
            nom.setMinWidth(Region.USE_PREF_SIZE);
            // Les badges vont sous le nom : sur une seule ligne, le nom serait tronqué.
            VBox description = new VBox(4, nom);
            HBox badges = new HBox(6);
            if (ligne.modele() == meilleur) {
                badges.getChildren().add(badge("★ le plus précis", "badge-meilleur"));
            }
            if (ligne.modele() == modeleUtilise) {
                badges.getChildren().add(badge("utilisé pour la prévision", "badge-utilise"));
            }
            if (!badges.getChildren().isEmpty()) {
                description.getChildren().add(badges);
            }
            Metriques m = ligne.metriques();
            listeModeles.getChildren().add(m == null
                    ? ligneModele(description, "—", "—", "ligne-modele")
                    : ligneModele(description, Formats.kwh(m.mae()), Formats.kwh(m.rmse()), "ligne-modele"));
        }
    }

    private static HBox ligneModele(VBox description, String mae, String rmse, String style) {
        HBox.setHgrow(description, Priority.ALWAYS);
        description.setMaxWidth(Double.MAX_VALUE);
        Label valeurMae = new Label(mae);
        Label valeurRmse = new Label(rmse);
        for (Label valeur : List.of(valeurMae, valeurRmse)) {
            valeur.getStyleClass().add("valeur-modele");
        }
        HBox ligne = new HBox(10, description, valeurMae, valeurRmse);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.getStyleClass().add(style);
        return ligne;
    }

    private static Label badge(String texte, String style) {
        Label badge = new Label(texte);
        badge.getStyleClass().addAll("badge-analyse", style);
        badge.setMinWidth(Region.USE_PREF_SIZE);
        return badge;
    }

    // ----- T8.3 : anomalies -----

    private void afficherAnomalies(LocalDateTime maintenant) {
        descriptionDetecteur.setText(ia.getDetecteur().getNom() + " : " + ia.getDetecteur().decrire());
        List<Episode> episodes;
        try {
            episodes = ia.anomalies(maintenant);
        } catch (AnalyseImpossibleException e) {
            carteAnomalies.afficher("—", "il faut plus de 24 h d'historique");
            episodesAffiches = null;
            listeAnomalies.getChildren().setAll(texteVide(e.getMessage()));
            return;
        } catch (RuntimeException e) {
            log.warn("Détection des anomalies impossible", e);
            carteAnomalies.afficher("—", "détection impossible");
            episodesAffiches = null;
            listeAnomalies.getChildren().setAll(texteVide("La détection a échoué : " + e.getMessage()));
            return;
        }
        carteAnomalies.afficher(String.valueOf(episodes.size()), episodes.isEmpty()
                ? "rien d'inhabituel" : "dernière : " + Formats.jourHeure(episodes.get(0).debut()));
        if (episodes.equals(episodesAffiches)) {
            return; // rien de nouveau : on garde les lignes affichées
        }
        episodesAffiches = episodes;
        listeAnomalies.getChildren().clear();
        if (episodes.isEmpty()) {
            listeAnomalies.getChildren().add(texteVide("Aucune anomalie : chaque heure ressemble aux mêmes heures "
                    + "des jours précédents."));
        }
        episodes.forEach(episode -> listeAnomalies.getChildren().add(ligneAnomalie(episode)));
    }

    private static HBox ligneAnomalie(Episode episode) {
        Anomalie pire = episode.plusForte();
        String libelle = pire.gravite().toString();
        Label gravite = badge(libelle.substring(0, 1).toUpperCase(Locale.ROOT) + libelle.substring(1),
                "gravite-" + pire.gravite().name().toLowerCase(Locale.ROOT));
        LocalDateTime fin = episode.fin();
        // « sam. 5 déc. 14h → 15h » ; la date n'est répétée que si l'épisode passe minuit
        boolean memeJour = fin.toLocalDate().equals(episode.debut().toLocalDate())
                || fin.equals(episode.debut().toLocalDate().plusDays(1).atStartOfDay());
        String periode = Formats.jourHeure(episode.debut()) + " → " + (memeJour ? fin.format(HEURE) : Formats.jourHeure(fin));
        Label titre = new Label(periode);
        titre.getStyleClass().add("titre-anomalie");
        Label chiffres = new Label(Formats.kwh(episode.energie()) + " au lieu de " + Formats.kwh(episode.normale())
                + " habituellement (+" + Formats.kwh(episode.energie() - episode.normale()) + ") · " + pire.explication());
        chiffres.getStyleClass().add("detail-conseil");
        chiffres.setWrapText(true);
        String causes = episode.causes().isEmpty() ? "Cause probable : aucun appareil ne se distingue."
                : "Causes probables : " + episode.causes().stream()
                        .map(c -> c.appareil() + " (+" + Formats.kwh(c.surplusKwh()) + ")")
                        .collect(Collectors.joining(", "));
        Label explication = new Label(causes);
        explication.getStyleClass().add("causes-anomalie");
        explication.setWrapText(true);
        VBox textes = new VBox(3, titre, chiffres, explication);
        textes.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(textes, Priority.ALWAYS);
        HBox ligne = new HBox(12, gravite, textes);
        ligne.setAlignment(Pos.TOP_LEFT);
        ligne.getStyleClass().add("ligne-anomalie");
        return ligne;
    }

    // Ajoute un pic simulé sur une copie des données et regarde si le détecteur le signale.
    private void verifierDetection() {
        try {
            VerificationDetection verification = ia.verifierDetection(maintenant());
            String pic = "Pic simulé de +" + Formats.kwh(ServiceIA.PIC_DE_VERIFICATION_KWH) + " le "
                    + Formats.jourHeure(verification.instant()) + " (" + Formats.kwh(verification.valeurAvant()) + " → "
                    + Formats.kwh(verification.valeurAvecPic()) + ")";
            if (verification.signale()) {
                afficherMessage(resultatVerification, "✓  " + pic + " : signalé, " + verification.anomalie().explication()
                        + ". Vos vraies données ne sont pas modifiées.", SUCCES);
            } else {
                afficherMessage(resultatVerification, "✗  " + pic + " : non signalé par « "
                        + ia.getDetecteur().getNom() + " ».", ALERTE);
            }
        } catch (AnalyseImpossibleException e) {
            afficherMessage(resultatVerification, e.getMessage() + " " + ACCELERER, INFO);
        }
    }

    // ----- T8.2 : conseils -----

    private void afficherConseils(LocalDateTime maintenant) {
        List<Recommandation> conseils;
        String siAucun = "Aucun conseil pour l'instant : rien ne semble gaspiller d'énergie. L'IA regarde la consommation "
                + "des 7 derniers jours et l'état des appareils.";
        try {
            conseils = ia.recommandations(maintenant, contexte.getTarif());
        } catch (RuntimeException e) {
            log.warn("Conseils impossibles", e);
            conseils = List.of();
            siAucun = "Conseils indisponibles : " + e.getMessage();
        }
        double economies = conseils.stream().mapToDouble(Recommandation::economieMadMois).sum();
        carteEconomies.afficher(economies > 0 ? String.format(Locale.ROOT, "≈ %.0f MAD", economies) : "—",
                conseils.isEmpty() ? "aucun conseil pour l'instant"
                        : "par mois · " + conseils.size() + (conseils.size() == 1 ? " conseil" : " conseils"));
        resumeConseils.setText("« " + ia.getRecommandeur().getNom() + " » : " + ia.getRecommandeur().decrire());
        mettreAJourListe(listeConseils, cartesConseils, conseils, Recommandation::titre,
                () -> new CarteConseil(this::appliquer), CarteConseil::afficher, siAucun);
    }

    // Ce qu'a donné un geste, à afficher dans le bandeau.
    private record CompteRendu(String texte, boolean reussi) {
    }

    // Exécute le geste d'un conseil : éteindre, fermer, changer de tarif...
    private void appliquer(Recommandation conseil) {
        CompteRendu compteRendu = switch (conseil.geste()) {
            case Geste.Aucun aucun -> null;
            case Geste.Agir(Operation operation, List<String> appareils) -> agir(operation, appareils);
            case Geste.ChoisirTarif(String tarif) -> choisirTarif(tarif);
        };
        if (compteRendu != null) {
            afficherMessage(messageConseils, compteRendu.texte(), compteRendu.reussi() ? SUCCES : ALERTE);
        }
        afficherConseils(maintenant()); // le conseil suivi disparaît
    }

    private CompteRendu agir(Operation operation, List<String> noms) {
        List<String> faits = new ArrayList<>();
        for (Appareil appareil : contexte.getMaison().getAppareils()) {
            if (noms.contains(appareil.getNom()) && operation.sAppliqueA(appareil)) {
                operation.appliquer(appareil);
                faits.add("« " + appareil.getNom() + " »");
            }
        }
        String verbe = operation.getVerbe().toLowerCase(Locale.ROOT);
        if (faits.isEmpty()) {
            return new CompteRendu("⚠  Impossible de " + verbe + " : " + String.join(", ", noms), false);
        }
        return new CompteRendu("✓  C'est fait : " + verbe + " " + String.join(", ", faits) + ".", true);
    }

    private CompteRendu choisirTarif(String nom) {
        for (Tarif tarif : contexte.getTarifs()) {
            if (tarif.getNom().equals(nom)) {
                contexte.setTarif(tarif);
                afficherPrevision(maintenant()); // le coût prévu change avec le tarif
                return new CompteRendu("✓  Tarif « " + nom + " » choisi : tous les coûts sont maintenant calculés "
                        + "avec ce tarif.", true);
            }
        }
        return new CompteRendu("⚠  Tarif introuvable : " + nom, false);
    }

    // ----- T8.5 : règles suggérées -----

    private void afficherSuggestions(LocalDateTime maintenant) {
        List<SuggestionRegle> suggestions;
        try {
            suggestions = ia.suggestions(maintenant).stream()
                    .filter(s -> !suggestionsIgnorees.contains(s.nom())).toList();
        } catch (RuntimeException e) {
            log.warn("Suggestions impossibles", e);
            suggestions = List.of();
        }
        mettreAJourListe(listeSuggestions, cartesSuggestions, suggestions, SuggestionRegle::nom,
                () -> new CarteSuggestion(this::creerRegle, this::ignorer), CarteSuggestion::afficher,
                "Aucune règle à suggérer pour l'instant. L'IA repère les gestes que vous refaites à la même heure "
                        + "(au moins 2 jours), les lampes allumées en plein jour et les appareils oubliés dans une pièce vide.");
    }

    private void creerRegle(SuggestionRegle suggestion) {
        try {
            contexte.getRegles().ajouter(suggestion.regle());
        } catch (IllegalArgumentException e) {
            afficherMessage(messageSuggestions, "⚠  " + e.getMessage(), ALERTE);
            return;
        }
        afficherMessage(messageSuggestions, "✓  Règle « " + suggestion.nom() + " » créée. Vous la retrouvez dans l'écran "
                + "« Règles », où vous pouvez la désactiver ou la supprimer.", SUCCES);
        // Elle agit tout de suite si sa condition est déjà vraie, même simulation en pause.
        contexte.getRegles().evaluer(maintenant());
        afficherSuggestions(maintenant()); // une règle qui existe n'est plus suggérée
        afficherConseils(maintenant());
    }

    private void ignorer(SuggestionRegle suggestion) {
        suggestionsIgnorees.add(suggestion.nom());
        afficherSuggestions(maintenant());
    }

    // ----- Outils -----

    /**
     * Met une liste de cartes à jour sans recréer celles qui restent : un bouton recréé pendant
     * qu'on clique dessus perdrait le clic. Les cartes sont retrouvées par une clé (le titre).
     */
    private static <T, C extends Node> void mettreAJourListe(VBox liste, Map<String, C> cartes, List<T> elements,
            Function<T, String> cle, Supplier<C> nouvelleCarte, BiConsumer<C, T> afficher, String texteSiVide) {
        if (elements.isEmpty()) {
            cartes.clear();
            boolean dejaAffiche = liste.getChildren().size() == 1
                    && liste.getChildren().get(0) instanceof Label texte && texte.getText().equals(texteSiVide);
            if (!dejaAffiche) {
                liste.getChildren().setAll(texteVide(texteSiVide));
            }
            return;
        }
        List<String> cles = new ArrayList<>();
        Map<String, Integer> vues = new HashMap<>();
        for (T element : elements) {
            String c = cle.apply(element);
            int n = vues.merge(c, 1, Integer::sum);
            cles.add(n == 1 ? c : c + " #" + n); // deux éléments de même titre restent distincts
        }
        if (!cles.equals(new ArrayList<>(cartes.keySet()))) {
            Map<String, C> anciennes = new HashMap<>(cartes);
            cartes.clear();
            for (String c : cles) {
                C carte = anciennes.get(c);
                cartes.put(c, carte != null ? carte : nouvelleCarte.get());
            }
            liste.getChildren().setAll(cartes.values());
        }
        for (int i = 0; i < elements.size(); i++) {
            afficher.accept(cartes.get(cles.get(i)), elements.get(i));
        }
    }

    private static Label texteVide(String texte) {
        Label vide = new Label(texte);
        vide.getStyleClass().add("texte-secondaire");
        vide.setWrapText(true);
        return vide;
    }

    // Affiche un bandeau de message ; style : SUCCES (vert), ALERTE (orange) ou INFO (cyan).
    private static void afficherMessage(Label message, String texte, String style) {
        message.setText(texte);
        message.getStyleClass().removeAll(SUCCES, ALERTE, INFO);
        message.getStyleClass().add(style);
        montrer(message, true);
    }

    private static void montrer(Region noeud, boolean visible) {
        noeud.setVisible(visible);
        noeud.setManaged(visible);
    }

    // ----- Accès pour les tests -----

    /**
     * Retourne les quatre cartes d'indicateurs : prévision, erreur, anomalies, économies.
     *
     * @return les cartes, dans l'ordre d'affichage
     */
    public List<CarteStatistique> getCartesStatistiques() {
        return List.of(cartePrevision, carteErreur, carteAnomalies, carteEconomies);
    }

    /**
     * Retourne le graphique de la consommation réelle et prévue.
     *
     * @return le graphique (série 0 : réel, série 1 : prévu)
     */
    public LineChart<Number, Number> getGraphique() {
        return graphique;
    }

    /**
     * Retourne la liste déroulante des modèles de prévision.
     *
     * @return la liste déroulante
     */
    public ComboBox<Predicteur> getChoixPredicteur() {
        return choixPredicteur;
    }

    /**
     * Retourne la liste déroulante des détecteurs d'anomalies.
     *
     * @return la liste déroulante
     */
    public ComboBox<DetecteurAnomalie> getChoixDetecteur() {
        return choixDetecteur;
    }

    /**
     * Retourne le nombre de lignes du tableau des modèles, en-tête compris.
     *
     * @return 0 s'il n'y a pas encore assez d'historique pour les comparer
     */
    public long getNombreLignesModeles() {
        return listeModeles.getChildren().stream().filter(HBox.class::isInstance).count();
    }

    /**
     * Retourne le nombre d'épisodes anormaux affichés.
     *
     * @return le nombre de lignes de la liste des anomalies
     */
    public long getNombreAnomaliesAffichees() {
        return listeAnomalies.getChildren().stream().filter(HBox.class::isInstance).count();
    }

    /**
     * Clique sur « Tester la détection ».
     *
     * @return le texte affiché en réponse
     */
    public String testerDetection() {
        boutonVerifier.fire();
        return resultatVerification.getText();
    }

    /**
     * Retourne les cartes des conseils affichés.
     *
     * @return les cartes, dans l'ordre d'affichage
     */
    public List<CarteConseil> getCartesConseils() {
        return List.copyOf(cartesConseils.values());
    }

    /**
     * Retourne les cartes des règles suggérées.
     *
     * @return les cartes, dans l'ordre d'affichage
     */
    public List<CarteSuggestion> getCartesSuggestions() {
        return List.copyOf(cartesSuggestions.values());
    }

    /**
     * Retourne le message affiché après un geste de conseil.
     *
     * @return le texte du message
     */
    public String getMessageConseils() {
        return messageConseils.getText();
    }

    /**
     * Retourne le message affiché après la création d'une règle suggérée.
     *
     * @return le texte du message
     */
    public String getMessageSuggestions() {
        return messageSuggestions.getText();
    }
}
