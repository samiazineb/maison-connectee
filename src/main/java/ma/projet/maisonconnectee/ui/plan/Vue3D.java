package ma.projet.maisonconnectee.ui.plan;

import java.util.ArrayList;
import java.util.List;

import javafx.animation.Animation;
import javafx.animation.ScaleTransition;
import javafx.geometry.Point2D;
import javafx.geometry.Point3D;
import javafx.geometry.VPos;
import javafx.scene.AmbientLight;
import javafx.scene.Cursor;
import javafx.scene.DirectionalLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Sphere;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.util.Duration;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import ma.projet.maisonconnectee.ui.modele.AppareilVM;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.FenetrePlacee;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Meuble;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Mur;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Ouverture;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Zone;

/**
 * Maquette 3D de la maison (jumeau numérique), construite à partir du même {@link PlanMaison}
 * que le plan 2D : sols, murs avec portes et fenêtres, meubles et appareils.
 *
 * <p>On la fait pivoter en glissant la souris et on zoome avec la molette. Les appareils sont
 * des sphères qui changent de couleur selon leur état (et s'illuminent quand ils sont allumés) ;
 * un clic les pilote. Les lampes allumées éclairent le sol, les volets roulants descendent sur
 * leur fenêtre, et la lumière ambiante suit le jour et la nuit de la simulation.
 */
public final class Vue3D extends StackPane {

    private static final double U = Atelier3D.U;
    private static final double INCLINAISON = 58;
    private static final double ORIENTATION = -18;
    private static final double DISTANCE = 2700;
    /**
     * Les murs sont coupés à hauteur d'appui, comme sur une maquette d'architecte : sinon, vus en
     * biais, ils cacheraient l'intérieur des pièces (le dessus de la coupe est foncé, comme les
     * murs du plan 2D).
     */
    private static final double HAUTEUR_COUPE = 1.35;
    private static final double BAS_VITRAGE = 0.8;
    private static final double HAUTEUR_VITRAGE = HAUTEUR_COUPE - BAS_VITRAGE;

    private final PlanMaison plan;
    private final Runnable apresAction;
    private final Atelier3D atelier = new Atelier3D();
    private final Group monde = new Group();
    private final Group transparents = new Group();
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private final Rotate inclinaison = new Rotate(INCLINAISON, Rotate.X_AXIS);
    private final Rotate orientation = new Rotate(ORIENTATION, Rotate.Y_AXIS);
    private final AmbientLight ambiante = new AmbientLight(Color.gray(0.72));
    private final DirectionalLight soleil = new DirectionalLight(Color.gray(0.5));
    private final SubScene sousScene;

    private final List<Sol3D> sols = new ArrayList<>();
    private final List<Appareil3D> appareils3D = new ArrayList<>();
    private final List<Tache3D> taches = new ArrayList<>();
    private final List<Volet3D> volets = new ArrayList<>();
    private final List<Etiquette3D> etiquettes = new ArrayList<>();

    private double distance = DISTANCE;
    private double sourisX;
    private double sourisY;

    /**
     * Construit la maquette.
     *
     * @param plan        la géométrie de la maison
     * @param appareils   les appareils à placer (un ViewModel par appareil)
     * @param apresAction appelé après chaque clic sur un appareil (pour tout rafraîchir)
     */
    public Vue3D(PlanMaison plan, List<AppareilVM> appareils, Runnable apresAction) {
        this.plan = plan;
        this.apresAction = apresAction;
        setMinSize(0, 0);
        setPrefSize(640, 440);
        setPickOnBounds(true);

        soleil.setDirection(new Point3D(-0.45, 1, 0.35));
        // Le centre de la maison est placé à l'origine : c'est autour de lui qu'on pivote.
        monde.getTransforms().add(new Translate(-plan.getLargeur() / 2 * U, 0, plan.getProfondeur() / 2 * U));
        construire(appareils);

        Group pivot = new Group(monde);
        pivot.getTransforms().addAll(inclinaison, orientation);

        sousScene = new SubScene(new Group(pivot), 640, 440, true, SceneAntialiasing.BALANCED);
        sousScene.setFill(Color.TRANSPARENT);
        camera.setFieldOfView(32);
        camera.setNearClip(50); // pas trop près : la profondeur reste précise (pas de scintillement)
        camera.setFarClip(30000);
        camera.setTranslateZ(-distance);
        sousScene.setCamera(camera);
        sousScene.widthProperty().bind(widthProperty());
        sousScene.heightProperty().bind(heightProperty());
        getChildren().add(sousScene);

        Rectangle decoupe = new Rectangle();
        decoupe.widthProperty().bind(widthProperty());
        decoupe.heightProperty().bind(heightProperty());
        decoupe.setArcWidth(36);
        decoupe.setArcHeight(36);
        setClip(decoupe);

        installerNavigation();
    }

    /**
     * Met la maquette à jour : états des appareils, lumières, volets, jour/nuit, températures.
     *
     * @param nuit      0 en plein jour, 1 en pleine nuit
     * @param thermique {@code true} pour colorer les sols selon la température
     */
    public void rafraichir(double nuit, boolean thermique) {
        ambiante.setColor(Color.gray(0.74).interpolate(Color.rgb(52, 60, 104), nuit));
        soleil.setColor(Color.gray(0.5).interpolate(Color.BLACK, nuit));
        sols.forEach(s -> s.rafraichir(thermique));
        etiquettes.forEach(e -> e.rafraichir(nuit));
        taches.forEach(t -> t.rafraichir(nuit));
        volets.forEach(Volet3D::rafraichir);
        appareils3D.forEach(Appareil3D::rafraichir);
    }

    /** Revient au point de vue de départ. */
    public void recentrer() {
        inclinaison.setAngle(INCLINAISON);
        orientation.setAngle(ORIENTATION);
        distance = DISTANCE;
        camera.setTranslateZ(-distance);
    }

    // ----- Construction -----

    private void construire(List<AppareilVM> appareils) {
        PhongMaterial terrain = new PhongMaterial(Color.WHITE);
        terrain.setDiffuseMap(Textures.terrain(plan.getLargeur() + 8, plan.getProfondeur() + 8));
        terrain.setSpecularColor(Color.BLACK);
        monde.getChildren().add(atelier.plaque(-4, -4, plan.getLargeur() + 8, plan.getProfondeur() + 8, -0.03, terrain));

        for (Zone zone : plan.getZones()) {
            PhongMaterial matiere = new PhongMaterial(Color.WHITE);
            matiere.setDiffuseMap(Textures.sol(zone));
            matiere.setSpecularColor(Color.gray(0.08));
            monde.getChildren().addAll(
                    atelier.plaque(zone.x(), zone.y(), zone.largeur(), zone.profondeur(), 0, matiere),
                    etiquette(zone));
            sols.add(new Sol3D(matiere, Pilotage.capteurTemperature(zone, appareils)));
        }

        for (Meuble meuble : plan.getMeubles()) {
            monde.getChildren().addAll(Meubles3D.construire(meuble, atelier));
        }
        for (Mur mur : plan.getMurs()) {
            construireMur(mur);
        }

        for (AppareilVM vm : appareils) {
            Appareil appareil = vm.getAppareil();
            Point2D position = plan.positionDe(appareil);
            if (Pilotage.estLampe(appareil)) {
                plan.zoneDe(appareil).ifPresent(zone -> {
                    Tache3D tache = new Tache3D(vm, position, zone);
                    taches.add(tache);
                    transparents.getChildren().add(tache.surface);
                });
            }
            if (appareil instanceof Volet) {
                plan.fenetreLaPlusProche(position).ifPresent(fenetre -> {
                    Volet3D volet = new Volet3D(vm, fenetre);
                    volets.add(volet);
                    monde.getChildren().add(volet.tablier);
                });
            }
            Appareil3D a3d = new Appareil3D(vm, position);
            appareils3D.add(a3d);
            monde.getChildren().add(a3d.boule);
        }

        // Les objets transparents (vitres, lumière au sol) sont ajoutés en dernier pour être
        // mélangés correctement avec ce qui est derrière eux.
        monde.getChildren().addAll(ambiante, soleil, transparents);
    }

    private void construireMur(Mur mur) {
        double t = mur.epaisseur();
        PhongMaterial enduit = atelier.matiere(mur.exterieur() ? "#e9e7e2" : "#f4f2ee");
        PhongMaterial coupe = atelier.matiere("#34313b");

        for (double[] morceau : mur.morceauxPleins()) {
            double debut = morceau[0] <= 0 ? -t / 2 : morceau[0];
            double fin = morceau[1] >= mur.longueur() ? mur.longueur() + t / 2 : morceau[1];
            double[] r = mur.rectangle(debut, fin, t);
            monde.getChildren().addAll(
                    atelier.boite(r, 0, HAUTEUR_COUPE, enduit),
                    atelier.boite(r, HAUTEUR_COUPE, 0.02, coupe));
        }
        for (Ouverture o : mur.ouvertures()) {
            switch (o.type()) {
                case FENETRE -> {
                    // Allège pleine, appui, puis la vitre jusqu'à la coupe.
                    double[] r = mur.rectangle(o.debut(), o.fin(), t);
                    monde.getChildren().addAll(
                            atelier.boite(r, 0, BAS_VITRAGE, enduit),
                            atelier.boite(mur.rectangle(o.debut(), o.fin(), t * 1.2), BAS_VITRAGE - 0.03, 0.03,
                                    atelier.matiere("#d9d4cb")));
                    PhongMaterial verre = new PhongMaterial(Color.rgb(150, 200, 235, 0.4));
                    verre.setSpecularColor(Color.WHITE);
                    verre.setSpecularPower(64);
                    transparents.getChildren().add(atelier.boite(mur.rectangle(o.debut(), o.fin(), 0.03),
                            BAS_VITRAGE, HAUTEUR_VITRAGE, verre));
                }
                case PORTE -> monde.getChildren().add(battant(mur, o));
                case PASSAGE -> {
                    // Un passage est une simple ouverture, sans porte.
                }
            }
        }
    }

    // Battant de porte ouvert à 90°, du côté où la porte s'ouvre.
    private Node battant(Mur mur, Ouverture o) {
        double sens = o.versPositif() ? 1 : -1;
        Point2D normale = mur.horizontal() ? new Point2D(0, sens) : new Point2D(sens, 0);
        Point2D charniere = mur.point(o.charniereAuDebut() ? o.debut() : o.fin())
                .add(normale.multiply(mur.epaisseur() / 2));
        Point2D bout = charniere.add(normale.multiply(o.largeur()));
        double[] r = mur.horizontal()
                ? new double[] {charniere.getX() - 0.025, Math.min(charniere.getY(), bout.getY()), 0.05, o.largeur()}
                : new double[] {Math.min(charniere.getX(), bout.getX()), charniere.getY() - 0.025, o.largeur(), 0.05};
        return atelier.boite(r, 0, HAUTEUR_COUPE, atelier.matiere(mur.exterieur() ? "#6b4a32" : "#b08a5e"));
    }

    /**
     * Nom de la pièce, sur une pastille couchée au sol. Vue depuis le sud, la pièce a son mur sud
     * devant elle : la pastille reste donc à distance de ce mur pour ne pas être cachée.
     */
    private Node etiquette(Zone zone) {
        Text texte = new Text(zone.piece());
        texte.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        texte.setTextOrigin(VPos.CENTER);
        double largeur = texte.getLayoutBounds().getWidth();
        double hauteur = texte.getLayoutBounds().getHeight() + 12;
        texte.setTranslateX(-largeur / 2);
        texte.setTranslateZ(-2); // 2 cm au-dessus de la pastille, sinon les deux se disputent l'affichage

        Rectangle pastille = new Rectangle(-largeur / 2 - 16, -hauteur / 2, largeur + 32, hauteur);
        pastille.setArcWidth(hauteur);
        pastille.setArcHeight(hauteur);
        etiquettes.add(new Etiquette3D(pastille, texte));

        Group groupe = new Group(pastille, texte);
        groupe.getTransforms().add(new Rotate(-90, Rotate.X_AXIS)); // couchée sur le sol
        groupe.setTranslateX(zone.etiquetteX() * U);
        groupe.setTranslateY(-0.04 * U);
        groupe.setTranslateZ(-Math.min(zone.etiquetteY(), zone.y() + zone.profondeur() - 1.35) * U);
        groupe.setMouseTransparent(true);
        return groupe;
    }

    /** Pastille du nom d'une pièce : claire le jour, sombre la nuit. */
    private record Etiquette3D(Rectangle pastille, Text texte) {

        void rafraichir(double nuit) {
            pastille.setFill(Color.rgb(255, 255, 255, 0.9).interpolate(Color.rgb(22, 26, 42, 0.85), nuit));
            texte.setFill(Color.web("#1f2430").interpolate(Color.web("#e5e7eb"), nuit));
        }
    }

    // ----- Navigation -----

    private void installerNavigation() {
        setOnMousePressed(e -> {
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
        });
        setOnMouseDragged(e -> {
            orientation.setAngle(orientation.getAngle() - (e.getSceneX() - sourisX) * 0.35);
            inclinaison.setAngle(Math.max(15, Math.min(89, inclinaison.getAngle() + (e.getSceneY() - sourisY) * 0.25)));
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
        });
        setOnScroll(e -> {
            distance = Math.max(800, Math.min(7000, distance * (e.getDeltaY() > 0 ? 0.9 : 1.1)));
            camera.setTranslateZ(-distance);
            e.consume();
        });
        setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                recentrer();
            }
        });
    }

    // Hauteur de la sphère de chaque type d'appareil (m), sous la coupe des murs pour rester visible.
    private static double hauteur(TypeAppareil type) {
        return switch (type) {
            case LAMPE, LAMPE_VARIABLE -> 1.2;
            case CLIMATISEUR, CAMERA, CAPTEUR_MOUVEMENT, VENTILATEUR, DETECTEUR_FUMEE -> 1.1;
            case VOLET, CAPTEUR_OUVERTURE, CAPTEUR_LUMINOSITE -> 1.0;
            case ALARME, THERMOSTAT, CAPTEUR_TEMPERATURE, CAPTEUR_HUMIDITE -> 0.95;
            case SERRURE -> 0.9;
            case CHAUFFAGE -> 0.5;
            case PRISE -> 0.35;
        };
    }

    private static Color couleur(Pilotage.Etat etat) {
        return switch (etat) {
            case LUMIERE -> Color.web("#fbbf24");
            case MARCHE -> Color.web("#8b6cff");
            case ARRET -> Color.web("#4b5068");
            case CAPTEUR -> Color.web("#22d3ee");
            case PRESENCE, OUVERT -> Color.web("#f97316");
            case ALERTE, DEVERROUILLE -> Color.web("#ef4444");
            case VERROUILLE -> Color.web("#10b981");
            case VOLET_OUVERT -> Color.web("#cbd5e1");
            case VOLET_FERME -> Color.web("#475569");
        };
    }

    // ----- Éléments vivants de la maquette -----

    /** Le sol d'une pièce, teinté selon sa température quand le calque thermique est actif. */
    private record Sol3D(PhongMaterial matiere, CapteurTemperature capteur) {

        void rafraichir(boolean thermique) {
            Color teinte = Color.WHITE;
            if (thermique && capteur != null) {
                teinte = Color.WHITE.interpolate(Pilotage.couleurThermique(capteur.getMesure()), 0.6);
            }
            matiere.setDiffuseColor(teinte);
        }
    }

    /** La lumière d'une lampe allumée sur le sol de sa pièce. */
    private final class Tache3D {

        private final AppareilVM vm;
        private final PhongMaterial matiere = new PhongMaterial(Color.WHITE);
        private final MeshView surface;

        Tache3D(AppareilVM vm, Point2D position, Zone zone) {
            this.vm = vm;
            double portee = vm.getAppareil().getType() == TypeAppareil.LAMPE_VARIABLE ? 3.2 : 2.4;
            var image = Textures.tacheLumiere(zone, position.getX(), position.getY(), portee);
            matiere.setDiffuseMap(image);
            matiere.setSelfIlluminationMap(image);
            matiere.setSpecularColor(Color.BLACK);
            surface = atelier.plaque(zone.x(), zone.y(), zone.largeur(), zone.profondeur(), 0.02, matiere);
            surface.setMouseTransparent(true);
        }

        void rafraichir(double nuit) {
            double intensite = Pilotage.intensite(vm.getAppareil());
            surface.setVisible(intensite > 0);
            double alpha = Math.min(1, (0.35 + 0.65 * nuit) * Math.max(0.4, intensite));
            matiere.setDiffuseColor(Color.color(1, 1, 1, alpha));
        }
    }

    /** Le tablier d'un volet roulant : il descend devant la vitre quand le volet se ferme. */
    private final class Volet3D {

        private final AppareilVM vm;
        private final Box tablier;

        Volet3D(AppareilVM vm, FenetrePlacee fenetre) {
            this.vm = vm;
            Mur mur = fenetre.mur();
            Ouverture o = fenetre.ouverture();
            double[] r = mur.rectangle(o.debut(), o.fin(), 0.05);
            // Posé côté extérieur de la maison.
            double axe = mur.horizontal() ? mur.y1() : mur.x1();
            double centre = mur.horizontal() ? plan.getProfondeur() / 2 : plan.getLargeur() / 2;
            double decalage = Math.signum(axe - centre) * (mur.epaisseur() / 2 + 0.03);
            if (mur.horizontal()) {
                r[1] += decalage;
            } else {
                r[0] += decalage;
            }
            tablier = atelier.boite(r, BAS_VITRAGE, HAUTEUR_VITRAGE, atelier.matiere("#4b5563"));
            tablier.setMouseTransparent(true);
        }

        void rafraichir() {
            // Le tablier descend depuis le haut de la vitre, proportionnellement à la fermeture.
            double ferme = 1 - vm.niveauProperty().get() / 100.0;
            double h = Math.max(0.01, HAUTEUR_VITRAGE * ferme);
            tablier.setVisible(ferme > 0.01);
            tablier.setHeight(h * U);
            tablier.setTranslateY(-(HAUTEUR_COUPE - h / 2) * U);
        }
    }

    /** Un appareil : une sphère colorée selon son état, lumineuse quand il est actif, cliquable. */
    private final class Appareil3D {

        private final AppareilVM vm;
        private final PhongMaterial matiere = new PhongMaterial();
        private final Sphere boule;
        private final Tooltip infobulle = new Tooltip();
        private final ScaleTransition pulsation;

        Appareil3D(AppareilVM vm, Point2D position) {
            this.vm = vm;
            matiere.setSpecularColor(Color.gray(0.9));
            matiere.setSpecularPower(40);
            boule = atelier.boule(position.getX(), position.getY(), hauteur(vm.getAppareil().getType()), 0.16, matiere);

            infobulle.setShowDelay(Duration.millis(150));
            Tooltip.install(boule, infobulle);

            pulsation = new ScaleTransition(Duration.millis(650), boule);
            pulsation.setToX(1.6);
            pulsation.setToY(1.6);
            pulsation.setToZ(1.6);
            pulsation.setAutoReverse(true);
            pulsation.setCycleCount(Animation.INDEFINITE);

            if (Pilotage.estPilotable(vm)) {
                boule.setCursor(Cursor.HAND);
                boule.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY && e.isStillSincePress()) {
                        Pilotage.piloter(vm);
                        apresAction.run();
                    }
                    e.consume();
                });
            }
            boule.setOnMouseEntered(e -> agrandir(1.35));
            boule.setOnMouseExited(e -> agrandir(1));
        }

        private void agrandir(double facteur) {
            if (pulsation.getStatus() != Animation.Status.RUNNING) {
                boule.setScaleX(facteur);
                boule.setScaleY(facteur);
                boule.setScaleZ(facteur);
            }
        }

        void rafraichir() {
            Pilotage.Etat etat = Pilotage.etat(vm.getAppareil());
            Color c = couleur(etat);
            boolean lumineux = etat != Pilotage.Etat.ARRET && etat != Pilotage.Etat.VOLET_OUVERT
                    && etat != Pilotage.Etat.VOLET_FERME;
            double eclat = etat == Pilotage.Etat.CAPTEUR ? 0.45 : 0.8;
            matiere.setDiffuseColor(c);
            matiere.setSelfIlluminationMap(lumineux ? Textures.uni(c.deriveColor(0, 1, eclat, 1)) : null);

            boolean alerte = etat == Pilotage.Etat.PRESENCE || etat == Pilotage.Etat.ALERTE;
            if (alerte && pulsation.getStatus() != Animation.Status.RUNNING) {
                pulsation.play();
            } else if (!alerte && pulsation.getStatus() == Animation.Status.RUNNING) {
                pulsation.stop();
                agrandir(1);
            }
            infobulle.setText(Pilotage.infobulle(vm));
        }
    }
}
