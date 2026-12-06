package ma.projet.maisonconnectee.ui.plan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.BlendMode;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import ma.projet.maisonconnectee.ui.composant.Icones;
import ma.projet.maisonconnectee.ui.modele.AppareilVM;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.FenetrePlacee;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Meuble;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Mur;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Ouverture;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Zone;

/**
 * Plan 2D de la maison, vue de dessus, dessiné comme un plan d'architecte (T4.1 à T4.4).
 *
 * <p>Le dessin est fait en couches, de bas en haut : sols texturés, meubles, calque thermique,
 * voile de nuit, taches de lumière des lampes, murs, portes et fenêtres, étiquettes des pièces,
 * et enfin les appareils. Les appareils sont des pastilles cliquables qui reflètent leur état
 * en direct (allumé, mesure, alerte...). Le tout s'adapte à la taille de l'écran, et on peut
 * zoomer (molette) et se déplacer (glisser).
 */
public final class Vue2D extends StackPane {

    private static final double E = Textures.PX_PAR_METRE;
    private static final double MARGE = 0.4;
    private static final double RAYON = 15;
    private static final double ZOOM_MAX = 5;

    private static final Color MUR_EXTERIEUR = Color.web("#1c1b22");
    private static final Color MUR_INTERIEUR = Color.web("#2b2933");
    private static final Color VOILE_NUIT = Color.web("#070b24");

    private final PlanMaison plan;
    private final Runnable apresAction;
    private final double largeurDessin;
    private final double hauteurDessin;
    private final Group dessin = new Group();
    private final Group cadre = new Group(dessin);

    private final List<PieceDessinee> pieces = new ArrayList<>();
    private final List<Marqueur> marqueurs = new ArrayList<>();
    private final List<Halo> halos = new ArrayList<>();
    private final List<VoletDessine> volets = new ArrayList<>();

    private double zoom = 1;
    private double sourisX;
    private double sourisY;

    /**
     * Construit le plan.
     *
     * @param plan        la géométrie de la maison
     * @param appareils   les appareils à placer (un ViewModel par appareil)
     * @param apresAction appelé après chaque clic sur un appareil (pour tout rafraîchir)
     */
    public Vue2D(PlanMaison plan, List<AppareilVM> appareils, Runnable apresAction) {
        this.plan = plan;
        this.apresAction = apresAction;
        this.largeurDessin = (plan.getLargeur() + 2 * MARGE) * E;
        this.hauteurDessin = (plan.getProfondeur() + 2 * MARGE) * E;

        setMinSize(0, 0);
        setPrefSize(640, 440);
        setPickOnBounds(true);
        getChildren().add(cadre);
        construire(appareils);

        Rectangle decoupe = new Rectangle();
        decoupe.widthProperty().bind(widthProperty());
        decoupe.heightProperty().bind(heightProperty());
        decoupe.setArcWidth(36);
        decoupe.setArcHeight(36);
        setClip(decoupe);

        widthProperty().addListener(o -> ajuster());
        heightProperty().addListener(o -> ajuster());
        installerNavigation();
    }

    /**
     * Met le plan à jour : états des appareils, lumières, nuit, températures.
     *
     * @param nuit      0 en plein jour, 1 en pleine nuit
     * @param thermique {@code true} pour colorer les pièces selon leur température
     */
    public void rafraichir(double nuit, boolean thermique) {
        pieces.forEach(p -> p.rafraichir(nuit, thermique));
        halos.forEach(h -> h.rafraichir(nuit));
        volets.forEach(VoletDessine::rafraichir);
        marqueurs.forEach(Marqueur::rafraichir);
    }

    /** Revient au zoom de départ, plan centré. */
    public void recentrer() {
        zoom = 1;
        cadre.setTranslateX(0);
        cadre.setTranslateY(0);
        ajuster();
    }

    // ----- Construction -----

    private void construire(List<AppareilVM> appareils) {
        Rectangle fond = new Rectangle(largeurDessin, hauteurDessin, Color.TRANSPARENT);

        double demiMur = PlanMaison.EPAISSEUR_EXTERIEURE / 2;
        Rectangle socle = rect(-demiMur, -demiMur, plan.getLargeur() + 2 * demiMur, plan.getProfondeur() + 2 * demiMur);
        socle.setFill(MUR_EXTERIEUR);
        socle.setEffect(new DropShadow(BlurType.GAUSSIAN, Color.rgb(0, 0, 0, 0.6), 46, 0.15, 0, 14));

        Group sols = new Group();
        Group meubles = new Group();
        Group thermique = new Group();
        Group nuit = new Group();
        Group lumieres = new Group();
        Group murs = new Group();
        Group menuiseries = new Group();
        Group etiquettes = new Group();
        Group appareilsDessines = new Group();

        for (Zone zone : plan.getZones()) {
            Rectangle sol = rect(zone.x(), zone.y(), zone.largeur(), zone.profondeur());
            sol.setFill(new ImagePattern(Textures.sol(zone), 0, 0, 1, 1, true));
            sols.getChildren().add(sol);

            PieceDessinee piece = new PieceDessinee(zone, Pilotage.capteurTemperature(zone, appareils));
            pieces.add(piece);
            thermique.getChildren().add(piece.calqueThermique);
            nuit.getChildren().add(piece.voileNuit);
            etiquettes.getChildren().add(piece.etiquette);
        }

        for (Meuble meuble : plan.getMeubles()) {
            meubles.getChildren().add(Meubles2D.dessiner(meuble, E, px(0), py(0)));
        }
        meubles.setEffect(new DropShadow(BlurType.GAUSSIAN, Color.rgb(0, 0, 0, 0.32), 7, 0, 0, 2));

        for (Mur mur : plan.getMurs()) {
            dessinerMur(mur, murs, menuiseries);
        }
        murs.setEffect(new DropShadow(BlurType.GAUSSIAN, Color.rgb(0, 0, 0, 0.5), 5, 0, 0, 2));

        for (AppareilVM vm : appareils) {
            Appareil appareil = vm.getAppareil();
            Point2D position = plan.positionDe(appareil);
            if (Pilotage.estLampe(appareil)) {
                Halo halo = new Halo(vm, position, plan.zoneDe(appareil).orElse(null));
                halos.add(halo);
                lumieres.getChildren().add(halo.cercle);
            }
            if (appareil instanceof Volet) {
                plan.fenetreLaPlusProche(position).ifPresent(fenetre -> {
                    VoletDessine volet = new VoletDessine(vm, fenetre);
                    volets.add(volet);
                    menuiseries.getChildren().add(volet.tablier);
                });
            }
            Marqueur marqueur = new Marqueur(vm, position);
            marqueurs.add(marqueur);
            appareilsDessines.getChildren().add(marqueur);
        }

        dessin.getChildren().addAll(fond, socle, sols, meubles, thermique, nuit, lumieres,
                murs, menuiseries, etiquettes, appareilsDessines);
    }

    private void dessinerMur(Mur mur, Group murs, Group menuiseries) {
        double t = mur.epaisseur();
        Color couleur = mur.exterieur() ? MUR_EXTERIEUR : MUR_INTERIEUR;
        for (double[] morceau : mur.morceauxPleins()) {
            // Les bouts du mur sont prolongés d'une demi-épaisseur pour bien fermer les angles.
            double debut = morceau[0] <= 0 ? -t / 2 : morceau[0];
            double fin = morceau[1] >= mur.longueur() ? mur.longueur() + t / 2 : morceau[1];
            Rectangle r = rect(mur.rectangle(debut, fin, t));
            r.setFill(couleur);
            murs.getChildren().add(r);
        }
        for (Ouverture o : mur.ouvertures()) {
            menuiseries.getChildren().add(switch (o.type()) {
                case FENETRE -> fenetre(mur, o);
                case PORTE -> porte(mur, o);
                case PASSAGE -> seuil(mur, o);
            });
        }
    }

    // Symbole classique d'une fenêtre : cadre clair, vitrage bleu au milieu.
    private Node fenetre(Mur mur, Ouverture o) {
        double t = mur.epaisseur();
        Rectangle chassis = rect(mur.rectangle(o.debut(), o.fin(), t));
        chassis.setFill(Color.web("#eaf2f8"));
        chassis.setStroke(Color.web("#3d4652"));
        chassis.setStrokeWidth(1);
        Group g = new Group(chassis);
        for (double decalage : new double[] {-t / 5, t / 5}) {
            g.getChildren().add(ligneLeLong(mur, o.debut(), o.fin(), decalage, Color.web("#8fa3b5"), 1));
        }
        g.getChildren().add(ligneLeLong(mur, o.debut(), o.fin(), 0, Color.web("#4ea0dc"), 2.2));
        return g;
    }

    private Node seuil(Mur mur, Ouverture o) {
        Rectangle r = rect(mur.rectangle(o.debut(), o.fin(), mur.epaisseur()));
        r.setFill(Color.web("#d3ccbf"));
        r.setStroke(Color.web("#a69e90"));
        r.setStrokeWidth(0.8);
        return r;
    }

    // Porte : seuil, battant ouvert à 90° et arc en pointillés montrant son débattement.
    private Node porte(Mur mur, Ouverture o) {
        Group g = new Group(seuil(mur, o));
        double largeur = o.largeur();
        double sens = o.versPositif() ? 1 : -1;
        double direction = o.charniereAuDebut() ? 1 : -1;
        Point2D normale = mur.horizontal() ? new Point2D(0, sens) : new Point2D(sens, 0);
        Point2D longMur = mur.horizontal() ? new Point2D(direction, 0) : new Point2D(0, direction);
        Point2D charniere = mur.point(o.charniereAuDebut() ? o.debut() : o.fin())
                .add(normale.multiply(mur.epaisseur() / 2));
        Point2D bout = charniere.add(normale.multiply(largeur));

        Polyline arc = new Polyline();
        for (int i = 0; i <= 18; i++) {
            double a = Math.PI / 2 * i / 18;
            Point2D p = charniere.add(normale.multiply(largeur * Math.cos(a))).add(longMur.multiply(largeur * Math.sin(a)));
            arc.getPoints().addAll(px(p.getX()), py(p.getY()));
        }
        arc.setFill(null);
        arc.setStroke(Color.web("#8b8378"));
        arc.setStrokeWidth(1);
        arc.getStrokeDashArray().addAll(5.0, 4.0);

        Line battant = new Line(px(charniere.getX()), py(charniere.getY()), px(bout.getX()), py(bout.getY()));
        battant.setStroke(Color.web("#4a4038"));
        battant.setStrokeWidth(3);
        g.getChildren().addAll(arc, battant);
        return g;
    }

    private static Line ligneLeLong(Mur mur, double debut, double fin, double decalage, Color couleur, double epaisseur) {
        Point2D a = mur.point(debut);
        Point2D b = mur.point(fin);
        double dx = mur.horizontal() ? 0 : decalage;
        double dy = mur.horizontal() ? decalage : 0;
        Line l = new Line(px(a.getX() + dx), py(a.getY() + dy), px(b.getX() + dx), py(b.getY() + dy));
        l.setStroke(couleur);
        l.setStrokeWidth(epaisseur);
        return l;
    }

    // ----- Échelle et navigation -----

    private void ajuster() {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        double echelle = Math.min((getWidth() - 24) / largeurDessin, (getHeight() - 24) / hauteurDessin) * zoom;
        dessin.setScaleX(echelle);
        dessin.setScaleY(echelle);
    }

    private void installerNavigation() {
        setOnScroll(e -> {
            zoom = Math.max(1, Math.min(ZOOM_MAX, zoom * (e.getDeltaY() > 0 ? 1.12 : 1 / 1.12)));
            ajuster();
            e.consume();
        });
        setOnMousePressed(e -> {
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
        });
        setOnMouseDragged(e -> {
            cadre.setTranslateX(cadre.getTranslateX() + e.getSceneX() - sourisX);
            cadre.setTranslateY(cadre.getTranslateY() + e.getSceneY() - sourisY);
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
        });
        setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                recentrer();
            }
        });
    }

    // ----- Conversions mètres -> pixels -----

    private static double px(double x) {
        return (x + MARGE) * E;
    }

    private static double py(double y) {
        return (y + MARGE) * E;
    }

    private static Rectangle rect(double x, double y, double largeur, double profondeur) {
        return new Rectangle(px(x), py(y), largeur * E, profondeur * E);
    }

    private static Rectangle rect(double[] r) {
        return rect(r[0], r[1], r[2], r[3]);
    }

    // ----- Éléments vivants du plan -----

    /** Une pièce : son voile de nuit, son calque thermique et son étiquette (nom, surface, °C). */
    private static final class PieceDessinee {

        private final Zone zone;
        private final CapteurTemperature capteur;
        private final Rectangle calqueThermique;
        private final Rectangle voileNuit;
        private final VBox etiquette;
        private final Label detail = new Label();

        PieceDessinee(Zone zone, CapteurTemperature capteur) {
            this.zone = zone;
            this.capteur = capteur;

            calqueThermique = rect(zone.x(), zone.y(), zone.largeur(), zone.profondeur());
            calqueThermique.setOpacity(0.5);
            calqueThermique.setVisible(false);
            calqueThermique.setMouseTransparent(true);

            voileNuit = rect(zone.x(), zone.y(), zone.largeur(), zone.profondeur());
            voileNuit.setFill(VOILE_NUIT);
            voileNuit.setMouseTransparent(true);

            Label nom = new Label(zone.piece());
            nom.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #2b2621;");
            detail.setStyle("-fx-font-size: 11px; -fx-text-fill: #6f655b;");
            etiquette = new VBox(nom, detail);
            etiquette.setAlignment(Pos.CENTER);
            etiquette.setStyle("-fx-background-color: rgba(255,255,255,0.86); -fx-background-radius: 8;"
                    + " -fx-padding: 2 9 3 9;");
            etiquette.setMouseTransparent(true);
            etiquette.layoutXProperty().bind(etiquette.widthProperty().divide(-2).add(px(zone.etiquetteX())));
            etiquette.layoutYProperty().bind(etiquette.heightProperty().divide(-2).add(py(zone.etiquetteY())));
        }

        void rafraichir(double nuit, boolean thermique) {
            voileNuit.setOpacity(0.62 * nuit);
            String surface = String.format(Locale.ROOT, "%.0f m²", zone.surface());
            if (capteur == null) {
                detail.setText(surface);
                calqueThermique.setVisible(false);
                return;
            }
            double temperature = capteur.getMesure();
            detail.setText(String.format(Locale.ROOT, "%s · %.1f °C", surface, temperature));
            calqueThermique.setFill(Pilotage.couleurThermique(temperature));
            calqueThermique.setVisible(thermique);
        }
    }

    /** La tache de lumière d'une lampe allumée : elle éclaire le sol de sa pièce, pas au-delà des murs. */
    private static final class Halo {

        private final AppareilVM vm;
        private final Circle cercle;
        private final double rayonMax;

        Halo(AppareilVM vm, Point2D position, Zone zone) {
            this.vm = vm;
            rayonMax = (vm.getAppareil().getType() == TypeAppareil.LAMPE_VARIABLE ? 3.2 : 2.3) * E;
            cercle = new Circle(px(position.getX()), py(position.getY()), rayonMax);
            cercle.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 214, 150, 0.95)),
                    new Stop(0.4, Color.rgb(255, 190, 110, 0.45)),
                    new Stop(1, Color.rgb(255, 170, 80, 0))));
            cercle.setBlendMode(BlendMode.ADD);
            cercle.setMouseTransparent(true);
            if (zone != null) {
                cercle.setClip(rect(zone.x(), zone.y(), zone.largeur(), zone.profondeur()));
            }
        }

        void rafraichir(double nuit) {
            double intensite = Pilotage.intensite(vm.getAppareil());
            cercle.setVisible(intensite > 0);
            cercle.setRadius(rayonMax * (0.55 + 0.45 * intensite));
            cercle.setOpacity((0.3 + 0.7 * nuit) * Math.max(0.4, intensite));
        }
    }

    /** Le tablier d'un volet roulant, dessiné sur sa fenêtre quand il est (plus ou moins) fermé. */
    private static final class VoletDessine {

        private final AppareilVM vm;
        private final Rectangle tablier;

        VoletDessine(AppareilVM vm, FenetrePlacee fenetre) {
            this.vm = vm;
            Mur mur = fenetre.mur();
            Ouverture o = fenetre.ouverture();
            tablier = rect(mur.rectangle(o.debut(), o.fin(), mur.epaisseur()));
            double finX = mur.horizontal() ? 6 : 0;
            double finY = mur.horizontal() ? 0 : 6;
            tablier.setFill(new LinearGradient(0, 0, finX, finY, false, CycleMethod.REPEAT,
                    new Stop(0, Color.web("#5b6474")), new Stop(0.5, Color.web("#5b6474")),
                    new Stop(0.5, Color.web("#3c4350")), new Stop(1, Color.web("#3c4350"))));
            tablier.setStroke(Color.web("#1f2430"));
            tablier.setMouseTransparent(true);
        }

        void rafraichir() {
            double ouverture = vm.niveauProperty().get() / 100.0;
            tablier.setVisible(ouverture < 1);
            tablier.setOpacity(1 - ouverture);
        }
    }

    /** Apparence d'une pastille selon l'état de l'appareil. */
    private record Apparence(Paint fond, Color contour, String texte, Color lueur, Color onde) {
    }

    private static Apparence apparence(Pilotage.Etat etat) {
        return switch (etat) {
            case LUMIERE -> new Apparence(degrade("#fff3b0", "#f59e0b"), Color.WHITE, "#4a3300",
                    Color.rgb(251, 191, 36, 0.95), null);
            case MARCHE -> new Apparence(degrade("#8b6cff", "#22d3ee"), Color.WHITE, "white",
                    Color.rgb(124, 92, 255, 0.9), null);
            case ARRET -> new Apparence(Color.web("#2e3244"), Color.rgb(255, 255, 255, 0.85), "#e5e7eb",
                    Color.rgb(0, 0, 0, 0.5), null);
            case CAPTEUR -> new Apparence(Color.WHITE, Color.web("#06b6d4"), "#0f172a",
                    Color.rgb(6, 182, 212, 0.5), null);
            case PRESENCE -> new Apparence(Color.web("#fff7ed"), Color.web("#f97316"), "#7c2d12",
                    Color.rgb(249, 115, 22, 0.9), Color.web("#f97316"));
            case ALERTE -> new Apparence(Color.web("#ef4444"), Color.WHITE, "white",
                    Color.rgb(239, 68, 68, 0.95), Color.web("#ef4444"));
            case OUVERT -> new Apparence(Color.web("#fff7ed"), Color.web("#f97316"), "#7c2d12",
                    Color.rgb(249, 115, 22, 0.6), null);
            case VERROUILLE -> new Apparence(Color.web("#10b981"), Color.WHITE, "white",
                    Color.rgb(16, 185, 129, 0.8), null);
            case DEVERROUILLE -> new Apparence(Color.web("#ef4444"), Color.WHITE, "white",
                    Color.rgb(239, 68, 68, 0.8), null);
            case VOLET_OUVERT -> new Apparence(Color.web("#e2e8f0"), Color.web("#475569"), "#1e293b",
                    Color.rgb(0, 0, 0, 0.4), null);
            case VOLET_FERME -> new Apparence(Color.web("#475569"), Color.WHITE, "white",
                    Color.rgb(0, 0, 0, 0.5), null);
        };
    }

    private static LinearGradient degrade(String debut, String fin) {
        return new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(debut)), new Stop(1, Color.web(fin)));
    }

    /** La pastille d'un appareil : icône, état en couleur, valeur, onde d'alerte, clic pour piloter. */
    private final class Marqueur extends Group {

        private final AppareilVM vm;
        private final Circle onde = new Circle(RAYON);
        private final Circle pastille = new Circle(RAYON);
        private final Label icone = new Label();
        private final Label valeur = new Label();
        private final Tooltip infobulle = new Tooltip();
        private final DropShadow lueur = new DropShadow(BlurType.GAUSSIAN, Color.TRANSPARENT, 16, 0.3, 0, 0);
        private final Scale grossissement = new Scale(1, 1, 0, 0);
        private final Timeline pulsation;

        Marqueur(AppareilVM vm, Point2D position) {
            this.vm = vm;
            setLayoutX(px(position.getX()));
            setLayoutY(py(position.getY()));
            getTransforms().add(grossissement);

            onde.setFill(null);
            onde.setStrokeWidth(3);
            onde.setVisible(false);
            onde.setMouseTransparent(true);
            pastille.setStrokeWidth(2);
            pastille.setEffect(lueur);

            icone.setMouseTransparent(true);
            icone.layoutXProperty().bind(icone.widthProperty().divide(-2));
            icone.layoutYProperty().bind(icone.heightProperty().divide(-2));

            valeur.setMouseTransparent(true);
            valeur.setVisible(false);
            valeur.layoutXProperty().bind(valeur.widthProperty().divide(-2));
            valeur.setLayoutY(RAYON + 3);

            getChildren().addAll(onde, pastille, icone, valeur);

            infobulle.setShowDelay(Duration.millis(150));
            Tooltip.install(pastille, infobulle);

            pulsation = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(onde.radiusProperty(), RAYON), new KeyValue(onde.opacityProperty(), 0.95)),
                    new KeyFrame(Duration.seconds(1.4),
                            new KeyValue(onde.radiusProperty(), RAYON * 2.8), new KeyValue(onde.opacityProperty(), 0)));
            pulsation.setCycleCount(Animation.INDEFINITE);

            if (Pilotage.estPilotable(vm)) {
                pastille.setCursor(Cursor.HAND);
                pastille.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY && e.isStillSincePress()) {
                        Pilotage.piloter(vm);
                        rebondir();
                        apresAction.run();
                    }
                    e.consume();
                });
            }
            pastille.setOnMouseEntered(e -> grossir(1.22));
            pastille.setOnMouseExited(e -> grossir(1));
        }

        void rafraichir() {
            Pilotage.Etat etat = Pilotage.etat(vm.getAppareil());
            Apparence a = apparence(etat);
            pastille.setFill(a.fond());
            pastille.setStroke(a.contour());
            lueur.setColor(a.lueur());
            icone.setText(etat == Pilotage.Etat.DEVERROUILLE ? "🔓" : Icones.de(vm.getAppareil().getType()));
            icone.setStyle("-fx-font-size: 14px; -fx-text-fill: " + a.texte() + ";");

            String texte = Pilotage.valeurCourte(vm);
            valeur.setVisible(texte != null);
            if (texte != null) {
                String fond = etat == Pilotage.Etat.ALERTE ? "#ef4444"
                        : etat == Pilotage.Etat.PRESENCE || etat == Pilotage.Etat.OUVERT ? "#f97316"
                        : "rgba(15,23,42,0.86)";
                valeur.setText(texte);
                valeur.setStyle("-fx-background-color: " + fond + "; -fx-text-fill: white; -fx-font-size: 10px;"
                        + " -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 0 5 1 5;");
            }

            if (a.onde() != null) {
                onde.setStroke(a.onde());
                onde.setVisible(true);
                if (pulsation.getStatus() != Animation.Status.RUNNING) {
                    pulsation.play();
                }
            } else {
                pulsation.stop();
                onde.setVisible(false);
            }
            infobulle.setText(Pilotage.infobulle(vm));
        }

        private void grossir(double facteur) {
            new Timeline(new KeyFrame(Duration.millis(120),
                    new KeyValue(grossissement.xProperty(), facteur),
                    new KeyValue(grossissement.yProperty(), facteur))).play();
        }

        private void rebondir() {
            new Timeline(
                    new KeyFrame(Duration.millis(90),
                            new KeyValue(grossissement.xProperty(), 1.45), new KeyValue(grossissement.yProperty(), 1.45)),
                    new KeyFrame(Duration.millis(230),
                            new KeyValue(grossissement.xProperty(), 1.22), new KeyValue(grossissement.yProperty(), 1.22)))
                    .play();
        }
    }
}
