package ma.projet.maisonconnectee.ui.plan;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Point2D;
import javafx.scene.Node;

import ma.projet.maisonconnectee.ui.plan.PlanMaison.Meuble;

/**
 * Meubles en volume pour la maquette 3D. Comme en 2D, chaque meuble est décrit « dos au nord »
 * dans son repère (u le long du dos, v vers l'avant), puis converti en coordonnées du plan.
 */
final class Meubles3D {

    private static final String BOIS = "#a0714a";
    private static final String BOIS_FONCE = "#6e4a30";
    private static final String BOIS_CLAIR = "#c49a6c";
    private static final String TISSU = "#5f6f88";
    private static final String TISSU_FONCE = "#46536a";
    private static final String BLANC = "#f8fafc";

    private Meubles3D() {
    }

    /**
     * @param m un meuble
     * @param a l'atelier 3D
     * @return les formes qui le composent
     */
    static List<Node> construire(Meuble m, Atelier3D a) {
        double w = m.largeurFace();
        double d = m.profondeurFace();
        double cx = m.x() + m.largeur() / 2;
        double cy = m.y() + m.profondeur() / 2;
        List<Node> n = new ArrayList<>();
        switch (m.type()) {
            case LIT_DOUBLE, LIT_SIMPLE -> {
                boolean double_ = m.type() == PlanMaison.TypeMeuble.LIT_DOUBLE;
                n.add(a.boite(r(m, 0, 0, w, d), 0, 0.3, a.matiere(BOIS)));
                n.add(a.boite(r(m, 0, 0, w, 0.08), 0, 0.95, a.matiere(BOIS_FONCE)));
                n.add(a.boite(r(m, 0.04, 0.08, w - 0.08, d - 0.12), 0.3, 0.2, a.matiere("#f5f2ec")));
                int oreillers = double_ ? 2 : 1;
                double largeur = (w - 0.16 - (oreillers - 1) * 0.08) / oreillers;
                for (int i = 0; i < oreillers; i++) {
                    n.add(a.boite(r(m, 0.08 + i * (largeur + 0.08), 0.14, largeur, 0.3), 0.5, 0.12, a.matiere("#ffffff")));
                }
                n.add(a.boite(r(m, 0.03, d * 0.36, w - 0.06, d * 0.64 - 0.04), 0.5, 0.07,
                        a.matiere(double_ ? "#5f74c2" : "#45a68c")));
            }
            case TABLE_NUIT -> n.add(a.boite(r(m, 0, 0, w, d), 0, 0.5, a.matiere(BOIS)));
            case ARMOIRE -> n.add(a.boite(r(m, 0, 0, w, d), 0, 2.0, a.matiere("#7a5539")));
            case CANAPE, FAUTEUIL -> {
                n.add(a.boite(r(m, 0, 0, w, d), 0, 0.42, a.matiere(TISSU)));
                n.add(a.boite(r(m, 0, 0, w, 0.22), 0.42, 0.42, a.matiere(TISSU_FONCE)));
                n.add(a.boite(r(m, 0, 0.22, 0.18, d - 0.22), 0.42, 0.2, a.matiere(TISSU_FONCE)));
                n.add(a.boite(r(m, w - 0.18, 0.22, 0.18, d - 0.22), 0.42, 0.2, a.matiere(TISSU_FONCE)));
            }
            case TABLE_BASSE -> n.add(a.boite(r(m, 0, 0, w, d), 0, 0.4, a.matiere(BOIS_CLAIR)));
            case MEUBLE_TV -> {
                n.add(a.boite(r(m, 0, 0, w, d), 0, 0.5, a.matiere("#3d3631")));
                n.add(a.boite(r(m, w * 0.1, 0.04, w * 0.8, 0.05), 0.55, 0.62, a.matiere("#0b0d10")));
            }
            case TAPIS -> n.add(a.boite(r(m, 0, 0, w, d), 0, 0.012, a.matiere("#a98272")));
            case TAPIS_ROND -> n.add(a.cylindre(cx, cy, Math.min(w, d) / 2, 0, 0.012, a.matiere("#9db8a8")));
            case PLAN_TRAVAIL -> n.add(a.boite(r(m, 0, 0, w, d), 0, 0.9, a.matiere("#e2ddd5")));
            case PLAQUE -> n.add(a.boite(r(m, 0, 0, w, d), 0.9, 0.012, a.matiere("#1f2329")));
            case EVIER -> n.add(a.boite(r(m, 0, 0, w, d), 0.9, 0.012, a.matiere("#aeb6bf")));
            case FRIGO -> n.add(a.boite(r(m, 0, 0, w, d), 0, 1.85, a.matiere("#e6e8eb")));
            case TABLE, BUREAU -> {
                String plateau = m.type() == PlanMaison.TypeMeuble.TABLE ? BOIS_CLAIR : BOIS;
                n.add(a.boite(r(m, 0, 0, w, d), 0.72, 0.05, a.matiere(plateau)));
                for (double[] p : new double[][] {{0.03, 0.03}, {w - 0.08, 0.03}, {0.03, d - 0.08}, {w - 0.08, d - 0.08}}) {
                    n.add(a.boite(r(m, p[0], p[1], 0.05, 0.05), 0, 0.72, a.matiere(BOIS_FONCE)));
                }
                if (m.type() == PlanMaison.TypeMeuble.BUREAU) {
                    n.add(a.boite(r(m, w * 0.36, d * 0.14, w * 0.28, d * 0.5), 0.77, 0.02, a.matiere("#2f3640")));
                }
            }
            case TABLE_RONDE -> {
                double rayon = Math.min(w, d) / 2;
                n.add(a.cylindre(cx, cy, rayon, 0.72, 0.05, a.matiere(BOIS_CLAIR)));
                n.add(a.cylindre(cx, cy, 0.06, 0, 0.72, a.matiere(BOIS_FONCE)));
                double distance = rayon + 0.18;
                for (int i = 0; i < 4; i++) {
                    double angle = Math.PI / 2 * i;
                    double x = cx + Math.cos(angle) * distance;
                    double y = cy + Math.sin(angle) * distance;
                    n.add(a.boite(x - 0.21, y - 0.21, 0.42, 0.42, 0, 0.46, a.matiere("#8a6a4c")));
                }
            }
            case CHAISE -> {
                n.add(a.boite(r(m, 0, 0, w, d), 0, 0.46, a.matiere("#8a6a4c")));
                n.add(a.boite(r(m, 0, 0, w, 0.07), 0.46, 0.45, a.matiere("#5e4632")));
            }
            case BAIGNOIRE -> {
                n.add(a.boite(r(m, 0, 0, w, d), 0, 0.55, a.matiere(BLANC)));
                n.add(a.boite(r(m, 0.07, 0.07, w - 0.14, d - 0.14), 0.552, 0.01, a.matiere("#bfe3f2")));
            }
            case LAVABO -> {
                n.add(a.boite(r(m, 0, 0, w, d), 0, 0.85, a.matiere(BLANC)));
                n.add(a.boite(r(m, w * 0.18, d * 0.3, w * 0.64, d * 0.56), 0.852, 0.01, a.matiere("#dbeafe")));
            }
            case WC -> {
                n.add(a.boite(r(m, w * 0.1, 0, w * 0.8, d * 0.28), 0, 0.8, a.matiere(BLANC)));
                n.add(a.boite(r(m, w * 0.18, d * 0.28, w * 0.64, d * 0.68), 0, 0.42, a.matiere(BLANC)));
            }
            case BIBLIOTHEQUE -> n.add(a.boite(r(m, 0, 0, w, d), 0, 1.9, a.matiere("#5b3f2e")));
            case MEUBLE_BAS -> n.add(a.boite(r(m, 0, 0, w, d), 0, 0.8, a.matiere("#8a6a4f")));
            case PLANTE -> {
                double rayon = Math.min(w, d) / 2;
                n.add(a.cylindre(cx, cy, rayon * 0.6, 0, 0.38, a.matiere("#a8542e")));
                n.add(a.boule(cx, cy, 0.78, rayon * 1.05, a.matiere("#4f8f5f")));
            }
        }
        return n;
    }

    // Rectangle du repère du meuble (u, v, du, dv) converti en rectangle du plan.
    private static double[] r(Meuble m, double u, double v, double du, double dv) {
        Point2D p1 = m.versPlan(u, v);
        Point2D p2 = m.versPlan(u + du, v + dv);
        return new double[] {
            Math.min(p1.getX(), p2.getX()), Math.min(p1.getY(), p2.getY()),
            Math.abs(p2.getX() - p1.getX()), Math.abs(p2.getY() - p1.getY())
        };
    }
}
