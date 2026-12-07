package ma.projet.maisonconnectee.ui.composant;

import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import javafx.scene.control.Tooltip;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.ia.AnomalieDetecteeEvenement;
import ma.projet.maisonconnectee.ia.ServiceIA;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.regle.RegleDeclencheeEvenement;
import ma.projet.maisonconnectee.scenario.ScenarioExecuteEvenement;
import ma.projet.maisonconnectee.simulation.Abonnable;
import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.ui.Vue;

/**
 * Affiche des notifications (« toasts ») en bas de la fenêtre lors des événements importants
 * (T11.3) : une règle qui se déclenche, un scénario programmé qui se lance, une anomalie de
 * consommation détectée…
 *
 * <p>Le notificateur est un <b>observateur</b> du bus d'événements : les règles, les scénarios
 * et la surveillance des anomalies publient leurs événements sans savoir qu'il existe. Les
 * événements arrivent du fil de l'horloge : l'affichage est donc fait sur le fil de JavaFX
 * ({@link Platform#runLater(Runnable)}).
 *
 * <p>Chaque notification apparaît en glissant, disparaît seule après quelques secondes (sauf si
 * la souris est dessus) et, si on clique dessus, ouvre l'écran concerné. Au plus
 * {@value #VISIBLES_MAX} sont visibles en même temps : la plus ancienne laisse sa place.
 */
public class Notificateur {

    /** Nombre maximal de notifications affichées en même temps. */
    public static final int VISIBLES_MAX = 4;

    private static final Duration DUREE_AFFICHAGE = Duration.seconds(6);
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    /** La nature d'une notification : elle choisit l'icône et la couleur. */
    public enum Genre {
        /** Information. */
        INFO("ℹ", "toast-info"),
        /** Quelque chose a réussi. */
        SUCCES("✓", "toast-succes"),
        /** À surveiller. */
        ALERTE("⚠", "toast-alerte"),
        /** Quelque chose a échoué. */
        ERREUR("✗", "toast-erreur");

        private final String icone;
        private final String classeCss;

        Genre(String icone, String classeCss) {
            this.icone = icone;
            this.classeCss = classeCss;
        }
    }

    private final VBox couche;
    private final Consumer<Vue> navigation;

    /**
     * Crée le notificateur.
     *
     * @param couche     le conteneur (au-dessus des écrans) où empiler les notifications
     * @param bus        le bus des écrans, pour écouter les événements
     * @param navigation ouvre un écran quand on clique sur une notification
     */
    public Notificateur(VBox couche, Abonnable bus, Consumer<Vue> navigation) {
        this.couche = Objects.requireNonNull(couche);
        this.navigation = Objects.requireNonNull(navigation);
        couche.getStyleClass().add("couche-notifications");
        couche.setPickOnBounds(false); // les clics à côté des notifications passent aux écrans
        couche.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        couche.setAlignment(Pos.BOTTOM_RIGHT);
        bus.abonner(RegleDeclencheeEvenement.class, e -> Platform.runLater(() -> surRegle(e)));
        bus.abonner(ScenarioExecuteEvenement.class, e -> Platform.runLater(() -> surScenario(e)));
        bus.abonner(AnomalieDetecteeEvenement.class, e -> Platform.runLater(() -> surAnomalie(e)));
    }

    // ----- Événements -----

    private void surRegle(RegleDeclencheeEvenement e) {
        String nom = Libelles.cite(e.regle().getNom());
        if (!e.reussie()) {
            afficher(Genre.ERREUR, Messages.t("toast.regle.echec", nom), e.erreur(), Vue.REGLES);
            return;
        }
        Genre genre = e.regle().getPriorite() == Priorite.HAUTE ? Genre.ALERTE : Genre.INFO;
        afficher(genre, Messages.t("toast.regle.titre", nom, e.instant().format(HEURE)),
                Libelles.action(e.regle().getAction()), Vue.REGLES);
    }

    private void surScenario(ScenarioExecuteEvenement e) {
        if (!e.automatique()) {
            return; // lancé à la main : l'écran des scénarios l'affiche déjà
        }
        String nom = Libelles.cite(e.scenario().getNom());
        if (e.resultat().succes()) {
            afficher(Genre.SUCCES, Messages.t("toast.scenario.titre", nom, e.instant().format(HEURE)),
                    Messages.t("toast.scenario.message", e.resultat().reussies()), Vue.SCENARIOS);
        } else {
            afficher(Genre.ERREUR, Messages.t("toast.scenario.titre", nom, e.instant().format(HEURE)),
                    Messages.t("toast.scenario.erreurs", e.resultat().reussies(), e.resultat().erreurs().size()),
                    Vue.SCENARIOS);
        }
    }

    private void surAnomalie(AnomalieDetecteeEvenement e) {
        ServiceIA.Episode episode = e.episode();
        String message = Messages.t("toast.anomalie.message", Libelles.nombre(episode.energie(), 2),
                episode.debut().format(HEURE), episode.fin().format(HEURE), Libelles.nombre(episode.normale(), 2));
        if (!episode.causes().isEmpty()) {
            message += "\n" + Messages.t("toast.anomalie.cause", Libelles.cite(episode.causes().get(0).appareil()));
        }
        afficher(Genre.ALERTE, Messages.t("toast.anomalie.titre"), message, Vue.ANALYSES);
    }

    // ----- Affichage -----

    /**
     * Affiche une notification. À appeler sur le fil de JavaFX.
     *
     * @param genre       la nature de la notification
     * @param titre       le titre, en gras
     * @param message     le texte (peut être vide)
     * @param destination l'écran à ouvrir si on clique dessus, ou {@code null}
     */
    public void afficher(Genre genre, String titre, String message, Vue destination) {
        Label icone = new Label(genre.icone);
        icone.getStyleClass().add("icone-toast");
        icone.setMinWidth(Region.USE_PREF_SIZE);
        Label libelleTitre = new Label(titre);
        libelleTitre.getStyleClass().add("titre-toast");
        libelleTitre.setWrapText(true);
        VBox textes = new VBox(2, libelleTitre);
        if (message != null && !message.isBlank()) {
            Label libelleMessage = new Label(message);
            libelleMessage.getStyleClass().add("message-toast");
            libelleMessage.setWrapText(true);
            textes.getChildren().add(libelleMessage);
        }
        HBox.setHgrow(textes, Priority.ALWAYS);
        Button fermer = new Button("×");
        fermer.getStyleClass().add("fermer-toast");
        fermer.setTooltip(new Tooltip(Messages.t("toast.fermer")));
        HBox toast = new HBox(10, icone, textes, fermer);
        toast.getStyleClass().addAll("toast", genre.classeCss);
        toast.setAlignment(Pos.TOP_LEFT);
        toast.setMaxWidth(380);
        toast.setPrefWidth(380);
        fermer.setOnAction(ev -> retirer(toast));
        if (destination != null) {
            toast.setCursor(Cursor.HAND);
            toast.setOnMouseClicked(ev -> {
                navigation.accept(destination);
                retirer(toast);
            });
        }

        while (couche.getChildren().size() >= VISIBLES_MAX) {
            couche.getChildren().remove(0);
        }
        couche.getChildren().add(toast);
        animerEntree(toast);

        // Disparition automatique, repoussée tant que la souris est sur la notification.
        PauseTransition attente = new PauseTransition(DUREE_AFFICHAGE);
        attente.setOnFinished(ev -> {
            if (toast.isHover()) {
                attente.playFromStart();
            } else {
                retirer(toast);
            }
        });
        attente.play();
    }

    /** @return les notifications actuellement affichées (pour les tests) */
    public VBox getCouche() {
        return couche;
    }

    private static void animerEntree(HBox toast) {
        toast.setOpacity(0);
        toast.setTranslateY(24);
        FadeTransition fondu = new FadeTransition(Duration.millis(220), toast);
        fondu.setToValue(1);
        TranslateTransition glisse = new TranslateTransition(Duration.millis(220), toast);
        glisse.setToY(0);
        new ParallelTransition(fondu, glisse).play();
    }

    private void retirer(HBox toast) {
        if (!couche.getChildren().contains(toast) || toast.getProperties().containsKey("retrait")) {
            return;
        }
        toast.getProperties().put("retrait", Boolean.TRUE);
        FadeTransition fondu = new FadeTransition(Duration.millis(200), toast);
        fondu.setToValue(0);
        fondu.setOnFinished(ev -> couche.getChildren().remove(toast));
        fondu.play();
    }
}
