package ma.projet.maisonconnectee.ui.plan;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import ma.projet.maisonconnectee.ui.plan.PlanMaison.Zone;

/**
 * Textures dessinées par le programme, pixel par pixel : parquet, carrelage, pierre...
 * Aucune image externe n'est nécessaire, et chaque pièce a un sol légèrement différent
 * (le hasard est initialisé avec le nom de la pièce, donc le dessin reste le même à chaque
 * lancement).
 */
final class Textures {

    /** Résolution des textures de sol : pixels par mètre. */
    static final double PX_PAR_METRE = 64;

    private static final Map<String, Image> SOLS = new HashMap<>();
    private static final Map<Color, Image> UNIS = new HashMap<>();

    private Textures() {
    }

    /**
     * @param zone une pièce
     * @return la texture de son sol, à la taille de la pièce
     */
    static Image sol(Zone zone) {
        return SOLS.computeIfAbsent(zone.piece(), nom -> dessinerSol(zone));
    }

    private static Image dessinerSol(Zone zone) {
        int w = Math.max(1, (int) Math.round(zone.largeur() * PX_PAR_METRE));
        int h = Math.max(1, (int) Math.round(zone.profondeur() * PX_PAR_METRE));
        WritableImage image = new WritableImage(w, h);
        PixelWriter pw = image.getPixelWriter();
        Random hasard = new Random(zone.piece().hashCode());
        switch (zone.sol()) {
            case PARQUET -> parquet(pw, w, h, hasard, 186, 136, 86);
            case PARQUET_CLAIR -> parquet(pw, w, h, hasard, 214, 180, 136);
            case CARRELAGE -> carrelage(pw, w, h, hasard, 29, 1, 230, 224, 212, 0.84);
            case MOSAIQUE -> carrelage(pw, w, h, hasard, 12, 1, 214, 230, 238, 0.84);
            case PIERRE -> carrelage(pw, w, h, hasard, 38, 2, 204, 199, 190, 0.8);
        }
        return image;
    }

    // Lames de bois décalées, avec des nuances et un léger veinage.
    private static void parquet(PixelWriter pw, int w, int h, Random r, int rr, int gg, int bb) {
        final int lame = 9;
        for (int y0 = 0; y0 < h; y0 += lame) {
            int x = -r.nextInt(90);
            while (x < w) {
                int longueur = 64 + r.nextInt(56);
                double teinte = r.nextGaussian() * 0.055;
                double phase = r.nextDouble() * 6.28;
                for (int px = Math.max(0, x); px < Math.min(w, x + longueur); px++) {
                    for (int py = y0; py < Math.min(h, y0 + lame); py++) {
                        boolean joint = py == y0 || px == x;
                        double veine = Math.sin((py - y0) * 0.9 + Math.sin(px * 0.045 + phase) * 2.2) * 0.035;
                        double f = 1 + teinte + veine + (r.nextDouble() - 0.5) * 0.03 - (joint ? 0.3 : 0);
                        pw.setArgb(px, py, argb(rr * f, gg * f, bb * f));
                    }
                }
                x += longueur;
            }
        }
    }

    // Carreaux carrés séparés par des joints, chaque carreau avec sa nuance.
    private static void carrelage(PixelWriter pw, int w, int h, Random r, int carreau, int joint,
                                  int rr, int gg, int bb, double fJoint) {
        int colonnes = w / carreau + 2;
        int lignes = h / carreau + 2;
        double[] teintes = new double[colonnes * lignes];
        for (int i = 0; i < teintes.length; i++) {
            teintes[i] = r.nextGaussian() * 0.025;
        }
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                boolean estJoint = px % carreau < joint || py % carreau < joint;
                double f = estJoint ? fJoint
                        : 1 + teintes[(py / carreau) * colonnes + px / carreau] + (r.nextDouble() - 0.5) * 0.035;
                pw.setArgb(px, py, argb(rr * f, gg * f, bb * f));
            }
        }
    }

    /**
     * Sol autour de la maison en 3D : fond bleu nuit quadrillé tous les mètres.
     *
     * @param largeurM   largeur (m)
     * @param profondeurM profondeur (m)
     * @return la texture
     */
    static Image terrain(double largeurM, double profondeurM) {
        final int pas = 24;
        int w = (int) Math.round(largeurM * pas);
        int h = (int) Math.round(profondeurM * pas);
        WritableImage image = new WritableImage(w, h);
        PixelWriter pw = image.getPixelWriter();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean trait = x % pas == 0 || y % pas == 0;
                pw.setArgb(x, y, trait ? argb(52, 60, 104) : argb(30, 35, 66));
            }
        }
        return image;
    }

    /**
     * Tache de lumière d'une lampe, dessinée dans le rectangle de sa pièce : elle s'arrête donc
     * aux murs, comme une vraie lumière.
     *
     * @param zone  la pièce de la lampe
     * @param x     position de la lampe (m, sur le plan)
     * @param y     position de la lampe (m, sur le plan)
     * @param rayon portée de la lumière (m)
     * @return une image transparente, chaude au centre
     */
    static Image tacheLumiere(Zone zone, double x, double y, double rayon) {
        final double pxm = 32;
        int w = Math.max(1, (int) Math.round(zone.largeur() * pxm));
        int h = Math.max(1, (int) Math.round(zone.profondeur() * pxm));
        WritableImage image = new WritableImage(w, h);
        PixelWriter pw = image.getPixelWriter();
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                double dx = zone.x() + (px + 0.5) / pxm - x;
                double dy = zone.y() + (py + 0.5) / pxm - y;
                double d = Math.hypot(dx, dy) / rayon;
                double alpha = d >= 1 ? 0 : Math.pow(1 - d, 1.6) * 0.9;
                pw.setArgb(px, py, ((int) Math.round(alpha * 255) << 24) | (255 << 16) | (206 << 8) | 132);
            }
        }
        return image;
    }

    /**
     * @param couleur une couleur
     * @return une image d'un pixel de cette couleur (sert à rendre un objet 3D lumineux)
     */
    static Image uni(Color couleur) {
        return UNIS.computeIfAbsent(couleur, c -> {
            WritableImage image = new WritableImage(1, 1);
            image.getPixelWriter().setColor(0, 0, c);
            return image;
        });
    }

    private static int argb(double r, double g, double b) {
        return 0xFF000000 | (borne(r) << 16) | (borne(g) << 8) | borne(b);
    }

    private static int borne(double v) {
        return (int) Math.max(0, Math.min(255, Math.round(v)));
    }
}
