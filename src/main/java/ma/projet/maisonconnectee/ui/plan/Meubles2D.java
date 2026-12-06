package ma.projet.maisonconnectee.ui.plan;

import java.util.Random;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Rotate;

import ma.projet.maisonconnectee.ui.plan.PlanMaison.Cote;
import ma.projet.maisonconnectee.ui.plan.PlanMaison.Meuble;

/**
 * Dessin des meubles vus de dessus, pour le plan 2D (comme sur un plan d'architecte).
 *
 * <p>Chaque meuble est dessiné « dos au nord » dans son propre repère (u le long du dos, v vers
 * l'avant), puis tourné selon le côté de son dos : un seul dessin par type de meuble suffit.
 */
final class Meubles2D {

    private static final Color BOIS = Color.web("#a0714a");
    private static final Color BOIS_FONCE = Color.web("#6e4a30");
    private static final Color BOIS_CLAIR = Color.web("#c49a6c");
    private static final Color TISSU = Color.web("#5f6f88");
    private static final Color TISSU_FONCE = Color.web("#46536a");
    private static final Color TISSU_CLAIR = Color.web("#7a8aa3");
    private static final Color BLANC = Color.web("#fbfcfd");
    private static final Color SANITAIRE = Color.web("#c3ccd6");
    private static final Color CHAISE = Color.web("#8a6a4c");
    private static final Color CHAISE_FONCE = Color.web("#5e4632");
    private static final Color[] TAPIS = {Color.web("#b07d6b"), Color.web("#7d93a8"), Color.web("#a69a7a")};
    private static final Color[] LIVRES = {
        Color.web("#b91c1c"), Color.web("#1d4ed8"), Color.web("#047857"), Color.web("#d97706"),
        Color.web("#6d28d9"), Color.web("#e5e7eb"), Color.web("#0f766e")
    };

    private Meubles2D() {
    }

    /**
     * Dessine un meuble.
     *
     * @param m        le meuble
     * @param e        échelle (pixels par mètre)
     * @param origineX position en pixels du point (0, 0) du plan
     * @param origineY position en pixels du point (0, 0) du plan
     * @return le dessin, déjà placé et orienté
     */
    static Node dessiner(Meuble m, double e, double origineX, double origineY) {
        double w = m.largeurFace() * e;
        double d = m.profondeurFace() * e;
        Group g = new Group();
        switch (m.type()) {
            case LIT_DOUBLE -> lit(g, w, d, e, 2, Color.web("#5f74c2"));
            case LIT_SIMPLE -> lit(g, w, d, e, 1, Color.web("#45a68c"));
            case TABLE_NUIT -> g.getChildren().addAll(
                    rect(0, 0, w, d, 5, BOIS, BOIS_FONCE, 1),
                    rond(w / 2, d / 2, Math.min(w, d) * 0.24, Color.web("#f6e7c1"), Color.web("#c9a96e"), 1));
            case ARMOIRE -> g.getChildren().addAll(
                    rect(0, 0, w, d, 3, Color.web("#7a5539"), BOIS_FONCE, 1),
                    trait(w / 2, d * 0.15, w / 2, d, BOIS_FONCE, 1),
                    trait(1, d - 2, w - 1, d - 2, BOIS_FONCE, 1.5));
            case CANAPE -> canape(g, w, d, e, 3);
            case FAUTEUIL -> canape(g, w, d, e, 1);
            case TABLE_BASSE -> g.getChildren().addAll(
                    rect(0, 0, w, d, 6, BOIS_CLAIR, BOIS_FONCE, 1),
                    rect(w * 0.14, d * 0.14, w * 0.72, d * 0.72, 4, Color.web("#d9b98f"), null, 0));
            case MEUBLE_TV -> g.getChildren().addAll(
                    rect(0, 0, w, d, 3, Color.web("#3d3631"), Color.web("#211d1a"), 1),
                    rect(w * 0.1, 0.03 * e, w * 0.8, 0.07 * e, 2, Color.web("#0b0d10"), null, 0));
            case TAPIS -> {
                Color c = TAPIS[Math.floorMod((int) (m.x() * 7 + m.y() * 3), TAPIS.length)];
                g.getChildren().addAll(
                        rect(0, 0, w, d, 6, c, null, 0),
                        rect(5, 5, w - 10, d - 10, 4, null, c.brighter(), 1.2));
            }
            case TAPIS_ROND -> {
                double r = Math.min(w, d) / 2;
                g.getChildren().addAll(
                        rond(w / 2, d / 2, r, Color.web("#9db8a8"), null, 0),
                        rond(w / 2, d / 2, r * 0.72, null, Color.web("#c6d8cd"), 1.5),
                        rond(w / 2, d / 2, r * 0.32, Color.web("#b9cfc2"), null, 0));
            }
            case PLAN_TRAVAIL -> g.getChildren().addAll(
                    rect(0, 0, w, d, 2, Color.web("#e4dfd7"), Color.web("#b5ada0"), 1),
                    trait(0, d - 2.5, w, d - 2.5, Color.web("#a39b8e"), 1.5));
            case PLAQUE -> {
                g.getChildren().add(rect(0, 0, w, d, 4, Color.web("#1f2329"), null, 0));
                for (double[] p : new double[][] {{0.27, 0.3}, {0.73, 0.3}, {0.27, 0.72}, {0.73, 0.72}}) {
                    g.getChildren().add(rond(w * p[0], d * p[1], Math.min(w, d) * 0.17, null, Color.web("#8b949e"), 1.4));
                }
            }
            case EVIER -> g.getChildren().addAll(
                    rect(0, 0, w, d, 4, Color.web("#cdd3d9"), Color.web("#9aa3ad"), 1),
                    rect(w * 0.08, d * 0.24, w * 0.84, d * 0.66, 6, Color.web("#b0b9c3"), Color.web("#8e98a3"), 0.8),
                    rond(w / 2, d * 0.57, 2.2, Color.web("#6b7480"), null, 0),
                    rect(w / 2 - 2, 1, 4, d * 0.24, 2, Color.web("#8a939c"), null, 0));
            case FRIGO -> g.getChildren().addAll(
                    rect(0, 0, w, d, 3, Color.web("#eceef0"), Color.web("#a3a9b0"), 1.2),
                    trait(2, d - 5, w - 2, d - 5, Color.web("#b9bfc6"), 1),
                    rect(w * 0.2, d - 3.2, w * 0.6, 2, 1, Color.web("#8f969d"), null, 0));
            case TABLE -> g.getChildren().addAll(
                    rect(0, 0, w, d, 4, BOIS_CLAIR, BOIS_FONCE, 1),
                    rect(4, 4, w - 8, d - 8, 3, null, Color.web("#b88d5f"), 0.8));
            case BUREAU -> g.getChildren().addAll(
                    rect(0, 0, w, d, 3, BOIS, BOIS_FONCE, 1),
                    rect(w * 0.36, d * 0.14, w * 0.28, d * 0.5, 3, Color.web("#2f3640"), Color.web("#1b1f25"), 1),
                    rect(w * 0.39, d * 0.68, w * 0.22, d * 0.18, 2, Color.web("#4b5563"), null, 0));
            case TABLE_RONDE -> tableRonde(g, w, d, e);
            case CHAISE -> g.getChildren().addAll(
                    rect(0, 0, w, d, 7, CHAISE, CHAISE_FONCE, 1),
                    rect(0, 0, w, 0.08 * e, 4, CHAISE_FONCE, null, 0));
            case BAIGNOIRE -> g.getChildren().addAll(
                    rect(0, 0, w, d, 16, BLANC, SANITAIRE, 1.2),
                    rect(0.07 * e, 0.07 * e, w - 0.14 * e, d - 0.14 * e, 14, Color.web("#cfe9f5"), Color.web("#a9cfe0"), 1),
                    rond(0.25 * e, d / 2, 2.5, Color.web("#7c8a99"), null, 0));
            case LAVABO -> g.getChildren().addAll(
                    rect(0, 0, w, d, 5, BLANC, SANITAIRE, 1),
                    ellipse(w / 2, d * 0.58, w * 0.32, d * 0.28, Color.web("#e0f2fe"), Color.web("#94a3b8"), 1),
                    rect(w / 2 - 1.5, 1.5, 3, d * 0.2, 1.5, Color.web("#94a3b8"), null, 0));
            case WC -> g.getChildren().addAll(
                    rect(w * 0.12, 0, w * 0.76, d * 0.28, 5, BLANC, SANITAIRE, 1),
                    ellipse(w / 2, d * 0.63, w * 0.34, d * 0.33, BLANC, SANITAIRE, 1.2),
                    ellipse(w / 2, d * 0.66, w * 0.2, d * 0.2, Color.web("#e8f1f7"), null, 0));
            case BIBLIOTHEQUE -> bibliotheque(g, w, d, m);
            case MEUBLE_BAS -> g.getChildren().addAll(
                    rect(0, 0, w, d, 3, Color.web("#8a6a4f"), Color.web("#5f4734"), 1),
                    trait(w / 3, 2, w / 3, d - 2, Color.web("#5f4734"), 1),
                    trait(2 * w / 3, 2, 2 * w / 3, d - 2, Color.web("#5f4734"), 1));
            case PLANTE -> plante(g, w, d);
        }
        g.setLayoutX(origineX + (m.x() + m.largeur() / 2) * e - w / 2);
        g.setLayoutY(origineY + (m.y() + m.profondeur() / 2) * e - d / 2);
        g.getTransforms().add(new Rotate(angle(m.dos()), w / 2, d / 2));
        g.setMouseTransparent(true);
        return g;
    }

    // Rotation (sens horaire à l'écran) qui amène le dos du meuble du nord vers son côté réel.
    private static double angle(Cote dos) {
        return switch (dos) {
            case NORD -> 0;
            case EST -> 90;
            case SUD -> 180;
            case OUEST -> 270;
        };
    }

    private static void lit(Group g, double w, double d, double e, int oreillers, Color couette) {
        double tete = 0.08 * e;
        g.getChildren().addAll(
                rect(0, 0, w, d, 6, BOIS, BOIS_FONCE, 1),
                rect(0, 0, w, tete, 3, BOIS_FONCE, null, 0),
                rect(3, tete, w - 6, d - tete - 3, 6, Color.web("#f5f2ec"), null, 0));
        double marge = 0.08 * e;
        double ecart = 0.08 * e;
        double largeur = (w - 2 * marge - (oreillers - 1) * ecart) / oreillers;
        for (int i = 0; i < oreillers; i++) {
            g.getChildren().add(rect(marge + i * (largeur + ecart), 0.14 * e, largeur, 0.3 * e, 8,
                    Color.WHITE, Color.web("#d6d3cd"), 1));
        }
        double yCouette = d * 0.36;
        g.getChildren().addAll(
                rect(3, yCouette, w - 6, d - yCouette - 3, 5, couette, couette.darker(), 1),
                rect(3, yCouette, w - 6, 0.16 * e, 4, couette.brighter(), null, 0));
    }

    private static void canape(Group g, double w, double d, double e, int coussins) {
        double dos = 0.22 * e;
        double accoudoir = 0.18 * e;
        g.getChildren().addAll(
                rect(0, 0, w, d, 8, TISSU, TISSU_FONCE, 1),
                rect(0, 0, w, dos, 6, TISSU_FONCE, null, 0),
                rect(0, 0, accoudoir, d, 6, TISSU_FONCE, null, 0),
                rect(w - accoudoir, 0, accoudoir, d, 6, TISSU_FONCE, null, 0));
        double largeur = (w - 2 * accoudoir - 4) / coussins;
        for (int i = 0; i < coussins; i++) {
            g.getChildren().add(rect(accoudoir + 2 + i * largeur + 1, dos + 2, largeur - 2, d - dos - 4, 6,
                    TISSU_CLAIR, TISSU_FONCE, 0.8));
        }
    }

    private static void tableRonde(Group g, double w, double d, double e) {
        double r = Math.min(w, d) / 2;
        double c = 0.21 * e;
        double distance = r + 0.18 * e;
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            double x = w / 2 + Math.cos(a) * distance;
            double y = d / 2 + Math.sin(a) * distance;
            g.getChildren().add(rect(x - c, y - c, 2 * c, 2 * c, 8, CHAISE, CHAISE_FONCE, 1));
        }
        g.getChildren().addAll(
                rond(w / 2, d / 2, r, BOIS_CLAIR, BOIS_FONCE, 1.2),
                rond(w / 2, d / 2, r * 0.25, Color.web("#e8d9bf"), null, 0));
    }

    private static void bibliotheque(Group g, double w, double d, Meuble m) {
        g.getChildren().add(rect(0, 0, w, d, 2, Color.web("#5b3f2e"), Color.web("#3d2a1f"), 1));
        Random hasard = new Random((long) (m.x() * 100 + m.y()));
        double x = 2;
        while (x < w - 3) {
            double largeur = Math.min(2.5 + hasard.nextDouble() * 3, w - 2 - x);
            g.getChildren().add(rect(x, 2, largeur, d * 0.72, 1, LIVRES[hasard.nextInt(LIVRES.length)], null, 0));
            x += largeur + 0.6;
        }
    }

    private static void plante(Group g, double w, double d) {
        double r = Math.min(w, d) / 2;
        g.getChildren().add(rond(w / 2, d / 2, r * 0.62, Color.web("#a8542e"), Color.web("#7c3a1d"), 1));
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            g.getChildren().add(rond(w / 2 + Math.cos(a) * r * 0.42, d / 2 + Math.sin(a) * r * 0.42, r * 0.42,
                    i % 2 == 0 ? Color.web("#3f7d4e") : Color.web("#5aa469"), null, 0));
        }
        g.getChildren().add(rond(w / 2, d / 2, r * 0.34, Color.web("#6fbf7d"), null, 0));
    }

    private static Rectangle rect(double x, double y, double w, double h, double arrondi,
                                  Color fond, Color contour, double epaisseur) {
        Rectangle r = new Rectangle(x, y, Math.max(0, w), Math.max(0, h));
        r.setArcWidth(arrondi);
        r.setArcHeight(arrondi);
        r.setFill(fond);
        if (contour != null) {
            r.setStroke(contour);
            r.setStrokeWidth(epaisseur);
        }
        return r;
    }

    private static Circle rond(double cx, double cy, double rayon, Color fond, Color contour, double epaisseur) {
        Circle c = new Circle(cx, cy, rayon);
        c.setFill(fond);
        if (contour != null) {
            c.setStroke(contour);
            c.setStrokeWidth(epaisseur);
        }
        return c;
    }

    private static Ellipse ellipse(double cx, double cy, double rx, double ry, Color fond, Color contour, double epaisseur) {
        Ellipse el = new Ellipse(cx, cy, rx, ry);
        el.setFill(fond);
        if (contour != null) {
            el.setStroke(contour);
            el.setStrokeWidth(epaisseur);
        }
        return el;
    }

    private static Line trait(double x1, double y1, double x2, double y2, Color couleur, double epaisseur) {
        Line l = new Line(x1, y1, x2, y2);
        l.setStroke(couleur);
        l.setStrokeWidth(epaisseur);
        return l;
    }
}
