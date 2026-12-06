package ma.projet.maisonconnectee.ui.plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javafx.geometry.Point2D;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Piece;

/**
 * Plan architectural de la maison, vue de dessus (Phase 4 — jumeau numérique).
 *
 * <p>Toutes les mesures sont en <b>mètres</b>. L'origine (0, 0) est le coin nord-ouest de la
 * maison ; x augmente vers l'est et y vers le sud. Le plan décrit uniquement la
 * <b>géométrie</b> : les pièces et leur sol, les murs avec leurs portes et fenêtres, les meubles
 * et l'emplacement de chaque appareil. Il ne contient aucun état : l'état (allumé, mesure...)
 * vient toujours des appareils du domaine.
 *
 * <p>Une seule description sert aux deux rendus : le plan 2D ({@link Vue2D}) et la maquette 3D
 * ({@link Vue3D}). On décrit la maison une fois, on la dessine de deux façons.
 */
public final class PlanMaison {

    /** Épaisseur des murs extérieurs (m). */
    public static final double EPAISSEUR_EXTERIEURE = 0.24;
    /** Épaisseur des cloisons (m). */
    public static final double EPAISSEUR_INTERIEURE = 0.12;

    /** Revêtement de sol d'une pièce. */
    public enum Sol { PARQUET, PARQUET_CLAIR, CARRELAGE, MOSAIQUE, PIERRE }

    /**
     * Une pièce dessinée sur le plan.
     *
     * @param piece      nom de la pièce du domaine qu'elle représente
     * @param x          bord ouest (m)
     * @param y          bord nord (m)
     * @param largeur    dimension est-ouest (m)
     * @param profondeur dimension nord-sud (m)
     * @param sol        revêtement de sol
     * @param etiquetteX position de l'étiquette (nom de la pièce)
     * @param etiquetteY position de l'étiquette
     */
    public record Zone(String piece, double x, double y, double largeur, double profondeur,
                       Sol sol, double etiquetteX, double etiquetteY) {

        /** @return la surface au sol, en m² */
        public double surface() {
            return largeur * profondeur;
        }

        /**
         * @param p un point du plan
         * @return {@code true} si le point est dans la pièce
         */
        public boolean contient(Point2D p) {
            return p.getX() >= x && p.getX() <= x + largeur && p.getY() >= y && p.getY() <= y + profondeur;
        }
    }

    /** Nature d'une ouverture dans un mur. */
    public enum TypeOuverture { PORTE, PASSAGE, FENETRE }

    /**
     * Une ouverture dans un mur, repérée par sa distance au début du mur.
     *
     * @param type             porte, passage (sans porte) ou fenêtre
     * @param debut            distance du début du mur au début de l'ouverture (m)
     * @param fin              distance du début du mur à la fin de l'ouverture (m)
     * @param versPositif      pour une porte : elle s'ouvre vers les x (ou y) croissants
     * @param charniereAuDebut pour une porte : la charnière est du côté du début de l'ouverture
     */
    public record Ouverture(TypeOuverture type, double debut, double fin,
                            boolean versPositif, boolean charniereAuDebut) {

        /** @return la largeur de l'ouverture (m) */
        public double largeur() {
            return fin - debut;
        }

        static Ouverture fenetre(double debut, double fin) {
            return new Ouverture(TypeOuverture.FENETRE, debut, fin, false, false);
        }

        static Ouverture passage(double debut, double fin) {
            return new Ouverture(TypeOuverture.PASSAGE, debut, fin, false, false);
        }

        static Ouverture porte(double debut, double fin, boolean versPositif, boolean charniereAuDebut) {
            return new Ouverture(TypeOuverture.PORTE, debut, fin, versPositif, charniereAuDebut);
        }
    }

    /**
     * Un mur droit, horizontal ou vertical, de (x1, y1) à (x2, y2), avec ses ouvertures.
     *
     * @param x1         début (m)
     * @param y1         début (m)
     * @param x2         fin (m)
     * @param y2         fin (m)
     * @param exterieur  mur extérieur (plus épais) ou cloison
     * @param ouvertures portes, passages et fenêtres du mur
     */
    public record Mur(double x1, double y1, double x2, double y2, boolean exterieur, List<Ouverture> ouvertures) {

        /** @return {@code true} si le mur est horizontal (est-ouest) */
        public boolean horizontal() {
            return y1 == y2;
        }

        /** @return la longueur du mur (m) */
        public double longueur() {
            return horizontal() ? x2 - x1 : y2 - y1;
        }

        /** @return l'épaisseur du mur (m) */
        public double epaisseur() {
            return exterieur ? EPAISSEUR_EXTERIEURE : EPAISSEUR_INTERIEURE;
        }

        /**
         * @param distance distance depuis le début du mur (m)
         * @return le point correspondant, sur l'axe du mur
         */
        public Point2D point(double distance) {
            return horizontal() ? new Point2D(x1 + distance, y1) : new Point2D(x1, y1 + distance);
        }

        /**
         * Retourne les morceaux pleins du mur, entre les ouvertures.
         *
         * @return des paires {début, fin}, en distance depuis le début du mur
         */
        public List<double[]> morceauxPleins() {
            List<Ouverture> triees = new ArrayList<>(ouvertures);
            triees.sort(Comparator.comparingDouble(Ouverture::debut));
            List<double[]> morceaux = new ArrayList<>();
            double curseur = 0;
            for (Ouverture o : triees) {
                if (o.debut() > curseur) {
                    morceaux.add(new double[] {curseur, o.debut()});
                }
                curseur = Math.max(curseur, o.fin());
            }
            if (curseur < longueur()) {
                morceaux.add(new double[] {curseur, longueur()});
            }
            return morceaux;
        }

        /**
         * Rectangle occupé par une portion du mur.
         *
         * @param debut     distance de début (m)
         * @param fin       distance de fin (m)
         * @param epaisseur épaisseur voulue, centrée sur l'axe du mur (m)
         * @return {x, y, largeur, profondeur}
         */
        public double[] rectangle(double debut, double fin, double epaisseur) {
            return horizontal()
                    ? new double[] {x1 + debut, y1 - epaisseur / 2, fin - debut, epaisseur}
                    : new double[] {x1 - epaisseur / 2, y1 + debut, epaisseur, fin - debut};
        }
    }

    /**
     * Une fenêtre repérée sur le plan (pour y accrocher un volet).
     *
     * @param mur       le mur qui la porte
     * @param ouverture l'ouverture correspondante
     */
    public record FenetrePlacee(Mur mur, Ouverture ouverture) {

        /** @return le centre de la fenêtre */
        public Point2D centre() {
            return mur.point((ouverture.debut() + ouverture.fin()) / 2);
        }
    }

    /** Point cardinal : côté du dos d'un meuble (tête de lit, dossier de canapé...). */
    public enum Cote { NORD, SUD, EST, OUEST }

    /** Les meubles qu'on sait dessiner. */
    public enum TypeMeuble {
        LIT_DOUBLE, LIT_SIMPLE, TABLE_NUIT, ARMOIRE, CANAPE, FAUTEUIL, TABLE_BASSE, MEUBLE_TV,
        TAPIS, TAPIS_ROND, PLAN_TRAVAIL, PLAQUE, EVIER, FRIGO, TABLE, TABLE_RONDE, CHAISE,
        BAIGNOIRE, LAVABO, WC, BUREAU, BIBLIOTHEQUE, MEUBLE_BAS, PLANTE
    }

    /**
     * Un meuble posé dans le rectangle (x, y, largeur, profondeur), son dos tourné vers {@code dos}.
     *
     * @param type       type de meuble
     * @param x          bord ouest (m)
     * @param y          bord nord (m)
     * @param largeur    dimension est-ouest (m)
     * @param profondeur dimension nord-sud (m)
     * @param dos        côté du dos du meuble
     */
    public record Meuble(TypeMeuble type, double x, double y, double largeur, double profondeur, Cote dos) {

        /** @return la largeur du meuble vu de face, c'est-à-dire le long de son dos (m) */
        public double largeurFace() {
            return dos == Cote.NORD || dos == Cote.SUD ? largeur : profondeur;
        }

        /** @return la profondeur du meuble, de son dos vers l'avant (m) */
        public double profondeurFace() {
            return dos == Cote.NORD || dos == Cote.SUD ? profondeur : largeur;
        }

        /**
         * Convertit un point du repère du meuble en point du plan. Dans le repère du meuble,
         * u court le long du dos (de gauche à droite) et v va du dos vers l'avant.
         *
         * @param u position le long du dos (m)
         * @param v position du dos vers l'avant (m)
         * @return le point du plan
         */
        public Point2D versPlan(double u, double v) {
            return switch (dos) {
                case NORD -> new Point2D(x + u, y + v);
                case SUD -> new Point2D(x + largeur - u, y + profondeur - v);
                case EST -> new Point2D(x + largeur - v, y + u);
                case OUEST -> new Point2D(x + v, y + profondeur - u);
            };
        }
    }

    private final double largeur;
    private final double profondeur;
    private final List<Zone> zones;
    private final List<Mur> murs;
    private final List<Meuble> meubles;
    private final Map<String, Point2D> positions;

    // Places calculées pour les appareils qui n'ont pas de position prévue sur le plan.
    private final Map<Integer, Point2D> positionsCalculees = new HashMap<>();
    private final Map<String, Integer> placesPrises = new HashMap<>();

    /**
     * Crée un plan.
     *
     * @param largeur    largeur totale de la maison (m)
     * @param profondeur profondeur totale de la maison (m)
     * @param zones      les pièces
     * @param murs       les murs
     * @param meubles    les meubles
     * @param positions  position de chaque appareil, par nom d'appareil
     */
    public PlanMaison(double largeur, double profondeur, List<Zone> zones, List<Mur> murs,
                      List<Meuble> meubles, Map<String, Point2D> positions) {
        this.largeur = largeur;
        this.profondeur = profondeur;
        this.zones = List.copyOf(zones);
        this.murs = List.copyOf(murs);
        this.meubles = List.copyOf(meubles);
        this.positions = Map.copyOf(positions);
    }

    /** @return la largeur totale (m) */
    public double getLargeur() {
        return largeur;
    }

    /** @return la profondeur totale (m) */
    public double getProfondeur() {
        return profondeur;
    }

    /** @return les pièces */
    public List<Zone> getZones() {
        return zones;
    }

    /** @return les murs */
    public List<Mur> getMurs() {
        return murs;
    }

    /** @return les meubles */
    public List<Meuble> getMeubles() {
        return meubles;
    }

    /**
     * @param nomPiece nom d'une pièce du domaine
     * @return sa zone sur le plan, si elle y figure
     */
    public Optional<Zone> zoneDe(String nomPiece) {
        return zones.stream().filter(z -> z.piece().equals(nomPiece)).findFirst();
    }

    /**
     * @param p un point du plan
     * @return la pièce qui contient ce point, s'il y en a une
     */
    public Optional<Zone> zoneContenant(Point2D p) {
        return zones.stream().filter(z -> z.contient(p)).findFirst();
    }

    /**
     * @param appareil un appareil
     * @return la zone de sa pièce, sinon celle où il est placé, s'il y en a une
     */
    public Optional<Zone> zoneDe(Appareil appareil) {
        Optional<Zone> parPiece = appareil.getPiece().map(Piece::getNom).flatMap(this::zoneDe);
        return parPiece.isPresent() ? parPiece : zoneContenant(positionDe(appareil));
    }

    /**
     * Retourne la position d'un appareil sur le plan : celle prévue pour lui, sinon une place
     * libre dans sa pièce (un appareil ajouté plus tard apparaît donc quand même).
     *
     * @param appareil l'appareil
     * @return sa position (m)
     */
    public Point2D positionDe(Appareil appareil) {
        Point2D prevue = positions.get(appareil.getNom());
        if (prevue != null) {
            return prevue;
        }
        return positionsCalculees.computeIfAbsent(appareil.getId(), id -> placeLibre(appareil));
    }

    private Point2D placeLibre(Appareil appareil) {
        Optional<Zone> zone = appareil.getPiece().map(Piece::getNom).flatMap(this::zoneDe);
        if (zone.isEmpty()) {
            return new Point2D(largeur / 2, profondeur / 2);
        }
        Zone z = zone.get();
        int rang = placesPrises.merge(z.piece(), 1, Integer::sum) - 1;
        int parLigne = Math.max(1, (int) ((z.largeur() - 0.6) / 0.6));
        return new Point2D(z.x() + 0.45 + (rang % parLigne) * 0.6,
                z.y() + z.profondeur() - 0.45 - (rang / parLigne) * 0.6);
    }

    /**
     * Retourne la fenêtre la plus proche d'un point (pour savoir quelle fenêtre un volet ferme).
     *
     * @param p un point du plan
     * @return la fenêtre la plus proche, s'il y a des fenêtres
     */
    public Optional<FenetrePlacee> fenetreLaPlusProche(Point2D p) {
        FenetrePlacee meilleure = null;
        double distanceMin = Double.MAX_VALUE;
        for (Mur mur : murs) {
            for (Ouverture o : mur.ouvertures()) {
                if (o.type() == TypeOuverture.FENETRE) {
                    FenetrePlacee f = new FenetrePlacee(mur, o);
                    double d = f.centre().distance(p);
                    if (d < distanceMin) {
                        distanceMin = d;
                        meilleure = f;
                    }
                }
            }
        }
        return Optional.ofNullable(meilleure);
    }

    /**
     * Construit le plan de la maison de démonstration ({@code MaisonDemo}) : 16 m × 11 m,
     * l'entrée, le salon et la cuisine au nord, le couloir au milieu, les chambres, la salle de
     * bain et le bureau au sud.
     *
     * @return le plan
     */
    public static PlanMaison demo() {
        List<Zone> zones = List.of(
                new Zone("Entrée", 0, 0, 4, 5, Sol.PIERRE, 2.6, 4.1),
                new Zone("Salon", 4, 0, 7, 5, Sol.PARQUET, 9.5, 3.8),
                new Zone("Cuisine", 11, 0, 5, 5, Sol.CARRELAGE, 12.2, 4.3),
                new Zone("Couloir", 0, 5, 16, 2, Sol.PARQUET_CLAIR, 13.6, 6.0),
                new Zone("Chambre parentale", 0, 7, 5, 4, Sol.PARQUET, 3.4, 8.9),
                new Zone("Chambre enfant", 5, 7, 4, 4, Sol.PARQUET_CLAIR, 7.2, 7.6),
                new Zone("Salle de bain", 9, 7, 3, 4, Sol.MOSAIQUE, 10.4, 8.25),
                new Zone("Bureau", 12, 7, 4, 4, Sol.PARQUET, 14.5, 7.6));

        List<Mur> murs = List.of(
                // Murs extérieurs (nord, sud, ouest, est)
                new Mur(0, 0, 16, 0, true, List.of(
                        Ouverture.fenetre(6.0, 9.0), Ouverture.fenetre(12.8, 15.0))),
                new Mur(0, 11, 16, 11, true, List.of(
                        Ouverture.fenetre(1.5, 3.5), Ouverture.fenetre(6.4, 8.4),
                        Ouverture.fenetre(10.0, 11.2), Ouverture.fenetre(13.5, 15.2))),
                new Mur(0, 0, 0, 11, true, List.of(
                        Ouverture.porte(1.6, 2.6, true, true), Ouverture.fenetre(5.4, 6.6))),
                new Mur(16, 0, 16, 11, true, List.of(
                        Ouverture.fenetre(1.4, 3.0), Ouverture.fenetre(5.4, 6.6), Ouverture.fenetre(8.2, 9.8))),
                // Cloison entre les pièces du nord et le couloir
                new Mur(0, 5, 16, 5, false, List.of(
                        Ouverture.passage(1.2, 2.4), Ouverture.passage(6.4, 8.2),
                        Ouverture.porte(14.0, 14.9, false, false))),
                // Cloison entre le couloir et les pièces du sud
                new Mur(0, 7, 16, 7, false, List.of(
                        Ouverture.porte(3.9, 4.8, true, false), Ouverture.porte(5.3, 6.2, true, true),
                        Ouverture.porte(9.3, 10.1, true, true), Ouverture.porte(12.4, 13.3, true, true))),
                // Cloisons nord-sud
                new Mur(4, 0, 4, 5, false, List.of(Ouverture.porte(3.0, 3.9, true, false))),
                new Mur(11, 0, 11, 5, false, List.of(Ouverture.passage(2.6, 4.4))),
                new Mur(5, 7, 5, 11, false, List.of()),
                new Mur(9, 7, 9, 11, false, List.of()),
                new Mur(12, 7, 12, 11, false, List.of()));

        List<Meuble> meubles = List.of(
                // Entrée
                new Meuble(TypeMeuble.MEUBLE_BAS, 1.4, 0.13, 1.5, 0.42, Cote.NORD),
                new Meuble(TypeMeuble.TAPIS, 0.2, 1.5, 1.1, 1.2, Cote.NORD),
                new Meuble(TypeMeuble.PLANTE, 3.45, 0.3, 0.45, 0.45, Cote.NORD),
                // Salon (coin télé + coin repas)
                new Meuble(TypeMeuble.TAPIS, 5.0, 0.6, 3.5, 2.5, Cote.NORD),
                new Meuble(TypeMeuble.MEUBLE_TV, 4.07, 0.6, 0.45, 1.8, Cote.OUEST),
                new Meuble(TypeMeuble.CANAPE, 7.3, 0.6, 0.95, 2.5, Cote.EST),
                new Meuble(TypeMeuble.FAUTEUIL, 5.2, 2.55, 0.85, 0.8, Cote.SUD),
                new Meuble(TypeMeuble.TABLE_BASSE, 5.65, 1.2, 0.95, 1.2, Cote.NORD),
                new Meuble(TypeMeuble.TABLE, 9.25, 0.95, 1.0, 1.8, Cote.NORD),
                new Meuble(TypeMeuble.CHAISE, 8.78, 1.15, 0.42, 0.42, Cote.OUEST),
                new Meuble(TypeMeuble.CHAISE, 8.78, 2.13, 0.42, 0.42, Cote.OUEST),
                new Meuble(TypeMeuble.CHAISE, 10.3, 1.15, 0.42, 0.42, Cote.EST),
                new Meuble(TypeMeuble.CHAISE, 10.3, 2.13, 0.42, 0.42, Cote.EST),
                new Meuble(TypeMeuble.PLANTE, 8.6, 4.35, 0.45, 0.45, Cote.NORD),
                // Cuisine
                new Meuble(TypeMeuble.PLAN_TRAVAIL, 11.6, 0.12, 4.28, 0.62, Cote.NORD),
                new Meuble(TypeMeuble.PLAN_TRAVAIL, 15.26, 0.74, 0.62, 2.6, Cote.EST),
                new Meuble(TypeMeuble.PLAQUE, 12.0, 0.18, 0.6, 0.5, Cote.NORD),
                new Meuble(TypeMeuble.EVIER, 13.6, 0.2, 0.8, 0.46, Cote.NORD),
                new Meuble(TypeMeuble.FRIGO, 15.2, 3.88, 0.68, 0.98, Cote.EST),
                new Meuble(TypeMeuble.TABLE_RONDE, 12.8, 2.2, 1.2, 1.2, Cote.NORD),
                // Couloir
                new Meuble(TypeMeuble.TAPIS, 1.0, 5.55, 14.0, 0.9, Cote.NORD),
                // Chambre parentale
                new Meuble(TypeMeuble.LIT_DOUBLE, 0.12, 8.2, 2.0, 1.6, Cote.OUEST),
                new Meuble(TypeMeuble.TABLE_NUIT, 0.12, 7.68, 0.45, 0.45, Cote.OUEST),
                new Meuble(TypeMeuble.TABLE_NUIT, 0.12, 9.87, 0.45, 0.45, Cote.OUEST),
                new Meuble(TypeMeuble.ARMOIRE, 2.0, 7.07, 1.7, 0.6, Cote.NORD),
                // Chambre enfant
                new Meuble(TypeMeuble.LIT_SIMPLE, 7.95, 8.9, 0.95, 1.9, Cote.SUD),
                new Meuble(TypeMeuble.TAPIS_ROND, 5.8, 8.3, 1.4, 1.4, Cote.NORD),
                new Meuble(TypeMeuble.BUREAU, 5.13, 10.25, 1.3, 0.6, Cote.SUD),
                new Meuble(TypeMeuble.CHAISE, 5.58, 9.72, 0.42, 0.42, Cote.NORD),
                // Salle de bain
                new Meuble(TypeMeuble.BAIGNOIRE, 9.1, 10.07, 1.75, 0.8, Cote.SUD),
                new Meuble(TypeMeuble.LAVABO, 11.4, 7.9, 0.5, 0.75, Cote.EST),
                new Meuble(TypeMeuble.WC, 11.33, 9.0, 0.58, 0.7, Cote.EST),
                // Bureau
                new Meuble(TypeMeuble.BUREAU, 13.4, 10.2, 2.0, 0.65, Cote.SUD),
                new Meuble(TypeMeuble.CHAISE, 14.19, 9.62, 0.42, 0.42, Cote.NORD),
                new Meuble(TypeMeuble.BIBLIOTHEQUE, 12.07, 8.1, 0.4, 2.0, Cote.OUEST),
                new Meuble(TypeMeuble.PLANTE, 15.42, 9.85, 0.42, 0.42, Cote.NORD));

        Map<String, Point2D> positions = new HashMap<>();
        // Entrée
        placer(positions, "Porte d'entrée", 0.36, 2.1);
        placer(positions, "Ouverture porte d'entrée", 0.36, 1.25);
        placer(positions, "Caméra de l'entrée", 0.36, 0.36);
        placer(positions, "Alarme", 0.36, 3.35);
        placer(positions, "Lampe de l'entrée", 2.2, 2.5);
        // Salon
        placer(positions, "Plafonnier du salon", 6.1, 1.8);
        placer(positions, "Lampadaire", 8.6, 0.48);
        placer(positions, "Thermostat du salon", 4.36, 4.5);
        placer(positions, "Climatiseur du salon", 10.62, 0.36);
        placer(positions, "Volet du salon", 7.5, 0.3);
        placer(positions, "Prise TV", 4.36, 2.75);
        placer(positions, "Température salon", 10.62, 4.6);
        placer(positions, "Luminosité salon", 6.25, 0.3);
        // Cuisine
        placer(positions, "Lampe de la cuisine", 13.4, 2.8);
        placer(positions, "Prise réfrigérateur", 14.85, 4.5);
        placer(positions, "Détecteur de fumée cuisine", 12.3, 1.45);
        placer(positions, "Température cuisine", 11.36, 1.3);
        placer(positions, "Fenêtre de la cuisine", 14.6, 0.3);
        // Couloir
        placer(positions, "Lampe du couloir", 8.0, 6.0);
        placer(positions, "Mouvement couloir", 2.8, 6.0);
        placer(positions, "Détecteur de fumée couloir", 10.8, 6.0);
        // Chambre parentale
        placer(positions, "Lampe de chevet", 0.35, 10.1);
        placer(positions, "Radiateur chambre parentale", 4.7, 9.85);
        placer(positions, "Volet chambre parentale", 2.5, 10.7);
        placer(positions, "Température chambre parentale", 3.7, 10.6);
        // Chambre enfant
        placer(positions, "Lampe chambre enfant", 6.5, 9.0);
        placer(positions, "Radiateur chambre enfant", 5.3, 8.3);
        placer(positions, "Volet chambre enfant", 7.25, 10.7);
        placer(positions, "Mouvement chambre enfant", 8.7, 7.4);
        // Salle de bain
        placer(positions, "Lampe salle de bain", 10.3, 9.3);
        placer(positions, "Sèche-serviettes", 9.28, 8.4);
        placer(positions, "VMC salle de bain", 11.0, 7.35);
        placer(positions, "Humidité salle de bain", 11.55, 10.45);
        // Bureau
        placer(positions, "Lampe de bureau", 13.75, 10.5);
        placer(positions, "Prise ordinateur", 15.05, 10.5);
        placer(positions, "Ventilateur du bureau", 14.6, 8.4);
        placer(positions, "Luminosité bureau", 15.75, 9.0);

        return new PlanMaison(16, 11, zones, murs, meubles, positions);
    }

    private static void placer(Map<String, Point2D> positions, String appareil, double x, double y) {
        positions.put(appareil, new Point2D(x, y));
    }
}
