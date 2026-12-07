package ma.projet.maisonconnectee.ui.composant;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.simulation.Abonnable;
import ma.projet.maisonconnectee.simulation.EventBus;
import ma.projet.maisonconnectee.simulation.Horloge;
import ma.projet.maisonconnectee.simulation.TicTacEvenement;

/**
 * Contrôle du temps simulé : heure, date, lecture / pause et vitesse (T3.4).
 *
 * <p>Il pilote l'{@link Horloge} de la phase 2 ({@code demarrer()}, {@code pause()},
 * {@code setVitesse()}) et s'abonne à ses battements sur l'{@link EventBus} pour afficher
 * l'heure simulée. Placé dans la barre du haut, il est visible depuis tous les écrans.
 */
public class ControleTemps extends HBox {

    /** Vitesses proposées par le bouton ⏩, en secondes simulées par seconde réelle. */
    static final int[] VITESSES = {1, 60, 600, 3600};

    private static final PseudoClass EN_MARCHE = PseudoClass.getPseudoClass("en-marche");
    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");
    // Le format de la date suit la langue choisie (T11.2) : « Lundi 7 décembre », « Monday 7 December »…
    private final DateTimeFormatter formatDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Messages.locale());

    private final Horloge horloge;
    private final Label heure = new Label();
    private final Label date = new Label();
    private final Button boutonLecture = new Button();
    private final Button boutonVitesse = new Button();
    private boolean enMarche;

    /**
     * Crée le contrôle, horloge à l'arrêt.
     *
     * @param horloge l'horloge de simulation à piloter
     * @param bus     le bus sur lequel l'horloge publie ses battements
     */
    public ControleTemps(Horloge horloge, Abonnable bus) {
        this.horloge = horloge;
        getStyleClass().add("controle-temps");
        setAlignment(Pos.CENTER_RIGHT);

        heure.getStyleClass().add("heure-simulee");
        date.getStyleClass().add("date-simulee");
        VBox horlogeTexte = new VBox(heure, date);
        horlogeTexte.setAlignment(Pos.CENTER_RIGHT);

        boutonLecture.getStyleClass().addAll("bouton-temps", "bouton-lecture");
        boutonLecture.setOnAction(e -> basculerLecture());
        boutonVitesse.getStyleClass().addAll("bouton-temps", "bouton-vitesse");
        boutonVitesse.setTooltip(new Tooltip(Messages.t("temps.vitesse")));
        boutonVitesse.setOnAction(e -> vitesseSuivante());

        getChildren().addAll(horlogeTexte, boutonLecture, boutonVitesse);

        // L'horloge publie depuis son propre fil : on revient sur le fil JavaFX pour afficher.
        bus.abonner(TicTacEvenement.class, e -> Platform.runLater(() -> afficherHeure(e.getInstant())));
        afficherHeure(horloge.maintenant());
        mettreAJourBoutons();
    }

    /** ▶ / ⏸ : démarre ou met en pause l'horloge. */
    public void basculerLecture() {
        if (enMarche) {
            horloge.pause();
        } else {
            horloge.demarrer();
        }
        enMarche = !enMarche;
        mettreAJourBoutons();
    }

    /** ⏩ : passe à la vitesse suivante (×1 → ×60 → ×600 → ×3600 → ×1...). */
    public void vitesseSuivante() {
        int actuelle = horloge.getVitesse();
        int suivante = VITESSES[0];
        for (int v : VITESSES) {
            if (v > actuelle) {
                suivante = v;
                break;
            }
        }
        horloge.setVitesse(suivante);
        mettreAJourBoutons();
    }

    private void afficherHeure(LocalDateTime instant) {
        heure.setText(instant.format(FORMAT_HEURE));
        String jour = instant.format(formatDate);
        date.setText(jour.substring(0, 1).toUpperCase(Messages.locale()) + jour.substring(1));
    }

    private void mettreAJourBoutons() {
        boutonLecture.setText(enMarche ? "⏸" : "▶");
        boutonLecture.setTooltip(new Tooltip(Messages.t(enMarche ? "temps.pause" : "temps.demarrer")));
        boutonVitesse.setText("⏩ ×" + horloge.getVitesse());
        pseudoClassStateChanged(EN_MARCHE, enMarche);
    }

    /**
     * Indique si la simulation est en cours.
     *
     * @return {@code true} si l'horloge tourne
     */
    public boolean isEnMarche() {
        return enMarche;
    }
}
