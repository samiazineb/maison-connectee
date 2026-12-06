package ma.projet.maisonconnectee.ui.plan;

import java.util.HashMap;
import java.util.Map;

import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.Sphere;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;

/**
 * Fabrique de formes 3D à partir des coordonnées du plan (en mètres).
 *
 * <p>Conversion : x du plan -> X 3D ; la hauteur z -> -Y (en JavaFX, Y pointe vers le bas) ;
 * y du plan -> -Z. Ainsi, vue de dessus, la maquette a la même orientation que le plan 2D
 * (nord en haut, est à droite).
 */
final class Atelier3D {

    /** Unités 3D par mètre. */
    static final double U = 100;

    private final Map<String, PhongMaterial> matieres = new HashMap<>();

    /**
     * @param couleur couleur CSS, par exemple {@code "#a0714a"}
     * @return une matière mate de cette couleur (partagée entre les objets)
     */
    PhongMaterial matiere(String couleur) {
        return matieres.computeIfAbsent(couleur, c -> {
            PhongMaterial m = new PhongMaterial(Color.web(c));
            m.setSpecularColor(Color.gray(0.15));
            m.setSpecularPower(20);
            return m;
        });
    }

    /**
     * Pavé posé dans un rectangle du plan.
     *
     * @param r       {x, y, largeur, profondeur} en mètres
     * @param z0      hauteur du bas (m)
     * @param hauteur hauteur du pavé (m)
     * @param m       matière
     * @return le pavé
     */
    Box boite(double[] r, double z0, double hauteur, PhongMaterial m) {
        return boite(r[0], r[1], r[2], r[3], z0, hauteur, m);
    }

    Box boite(double x, double y, double largeur, double profondeur, double z0, double hauteur, PhongMaterial m) {
        Box b = new Box(largeur * U, hauteur * U, profondeur * U);
        b.setTranslateX((x + largeur / 2) * U);
        b.setTranslateY(-(z0 + hauteur / 2) * U);
        b.setTranslateZ(-(y + profondeur / 2) * U);
        b.setMaterial(m);
        return b;
    }

    Cylinder cylindre(double cx, double cy, double rayon, double z0, double hauteur, PhongMaterial m) {
        Cylinder c = new Cylinder(rayon * U, hauteur * U);
        c.setTranslateX(cx * U);
        c.setTranslateY(-(z0 + hauteur / 2) * U);
        c.setTranslateZ(-cy * U);
        c.setMaterial(m);
        return c;
    }

    Sphere boule(double cx, double cy, double z, double rayon, PhongMaterial m) {
        Sphere s = new Sphere(rayon * U);
        s.setTranslateX(cx * U);
        s.setTranslateY(-z * U);
        s.setTranslateZ(-cy * U);
        s.setMaterial(m);
        return s;
    }

    /**
     * Surface horizontale (sol, tache de lumière) avec une image appliquée dans le même sens
     * que sur le plan 2D : le coin haut-gauche de l'image est au nord-ouest.
     *
     * @param x          bord ouest (m)
     * @param y          bord nord (m)
     * @param largeur    largeur (m)
     * @param profondeur profondeur (m)
     * @param z          hauteur (m)
     * @param m          matière (avec sa texture)
     * @return la surface
     */
    MeshView plaque(double x, double y, double largeur, double profondeur, double z, PhongMaterial m) {
        float x0 = (float) (x * U);
        float x1 = (float) ((x + largeur) * U);
        float z0 = (float) (-y * U);
        float z1 = (float) (-(y + profondeur) * U);
        float h = (float) (-z * U);
        // Normales données explicitement (vers le haut) : l'éclairage est juste quel que soit
        // le sens des triangles.
        TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_NORMAL_TEXCOORD);
        mesh.getPoints().addAll(x0, h, z0, x1, h, z0, x1, h, z1, x0, h, z1);
        mesh.getNormals().addAll(0, -1, 0);
        mesh.getTexCoords().addAll(0, 0, 1, 0, 1, 1, 0, 1);
        mesh.getFaces().addAll(0, 0, 0, 1, 0, 1, 2, 0, 2, 0, 0, 0, 2, 0, 2, 3, 0, 3);
        MeshView vue = new MeshView(mesh);
        vue.setCullFace(CullFace.NONE);
        vue.setMaterial(m);
        return vue;
    }
}
