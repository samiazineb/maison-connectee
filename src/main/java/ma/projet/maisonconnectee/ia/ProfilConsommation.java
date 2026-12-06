package ma.projet.maisonconnectee.ia;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Une « photographie » de la consommation de la maison sur une période : c'est ce que reçoit un
 * {@link Recommandeur} (T8.1, T8.2).
 *
 * <p>En apprentissage automatique, on appellerait ces valeurs des <i>caractéristiques</i>
 * (features) : on les calcule une fois à partir de l'historique et de l'état de la maison, puis
 * n'importe quel modèle peut les utiliser. Elles ne contiennent que des données simples (noms,
 * nombres, durées) : le profil peut être envoyé à un service distant.
 *
 * @param debut                 début de la période analysée
 * @param fin                   fin de la période analysée (l'instant de la photographie)
 * @param prixKwh               prix moyen du kWh avec le tarif actuel, en MAD
 * @param appareils             l'usage de chaque appareil (hors capteurs)
 * @param tarifs                le coût de la période avec chacun des tarifs proposés
 * @param pieces                l'état de chaque pièce au moment de la photographie
 * @param serieHoraire          la consommation de la maison heure par heure (kWh)
 * @param heuresChauffageEtClim nombre d'heures où chauffage et climatisation ont fonctionné en même temps
 */
public record ProfilConsommation(LocalDateTime debut, LocalDateTime fin, double prixKwh,
                                 List<UsageAppareil> appareils, List<CoutTarif> tarifs, List<EtatPiece> pieces,
                                 SerieTemporelle serieHoraire, double heuresChauffageEtClim) {

    /** Nombre de jours d'un mois, pour passer d'une moyenne par jour à une estimation par mois. */
    public static final int JOURS_PAR_MOIS = 30;
    /** Début du « plein jour » (heure) : il fait assez clair pour se passer de lampe. */
    public static final int DEBUT_PLEIN_JOUR = 9;
    /** Fin du « plein jour » (heure, exclue). */
    public static final int FIN_PLEIN_JOUR = 17;

    /**
     * L'usage d'un appareil pendant la période.
     *
     * @param nom             nom de l'appareil
     * @param piece           nom de sa pièce (« Sans pièce » s'il n'est pas installé)
     * @param type            son type
     * @param puissanceW      sa puissance nominale, en watts
     * @param allume          {@code true} s'il fonctionne au moment de la photographie
     * @param energieKwh      ce qu'il a consommé pendant la période, en kWh
     * @param heuresPleinJour ses heures de marche en plein jour (de 9 h à 17 h), sur la période
     * @param heuresPieceVide ses heures de marche alors que sa pièce était vide depuis au moins
     *                        15 min (0 si la pièce n'a pas de capteur de mouvement)
     * @param enMarcheDepuis  depuis combien de temps il fonctionne sans interruption (zéro s'il est éteint)
     */
    public record UsageAppareil(String nom, String piece, TypeAppareil type, double puissanceW, boolean allume,
                                double energieKwh, double heuresPleinJour, double heuresPieceVide,
                                Duration enMarcheDepuis) {

        /**
         * Vérifie l'usage.
         *
         * @throws NullPointerException si un champ objet est {@code null}
         */
        public UsageAppareil {
            Objects.requireNonNull(nom);
            Objects.requireNonNull(piece);
            Objects.requireNonNull(type);
            Objects.requireNonNull(enMarcheDepuis);
        }
    }

    /**
     * Le coût de la période avec un tarif.
     *
     * @param nom            nom du tarif
     * @param description    ses prix, par exemple « 1.20 MAD/kWh »
     * @param actuel         {@code true} si c'est le tarif choisi actuellement
     * @param cout           le coût de la période avec ce tarif, en MAD
     * @param energieCreuses l'énergie consommée en heures creuses avec ce tarif, en kWh
     * @param coutCreuses    le coût de cette énergie en heures creuses, en MAD
     */
    public record CoutTarif(String nom, String description, boolean actuel, double cout, double energieCreuses,
                            double coutCreuses) {

        /**
         * Vérifie le coût.
         *
         * @throws NullPointerException si le nom ou la description est {@code null}
         */
        public CoutTarif {
            Objects.requireNonNull(nom);
            Objects.requireNonNull(description);
        }
    }

    /**
     * L'état d'une pièce au moment de la photographie.
     *
     * @param nom                 nom de la pièce
     * @param voletOuvert         {@code true} si au moins un de ses volets est ouvert
     * @param sansMouvementDepuis depuis combien de temps aucun mouvement n'y a été détecté, ou
     *                            {@code null} si la pièce n'a pas de capteur de mouvement
     */
    public record EtatPiece(String nom, boolean voletOuvert, Duration sansMouvementDepuis) {

        /**
         * Vérifie l'état.
         *
         * @throws NullPointerException si le nom est {@code null}
         */
        public EtatPiece {
            Objects.requireNonNull(nom);
        }

        /**
         * Indique si la pièce a un capteur de mouvement.
         *
         * @return {@code true} si on sait si elle est occupée
         */
        public boolean surveillee() {
            return sansMouvementDepuis != null;
        }
    }

    /**
     * Vérifie le profil et rend ses listes non modifiables.
     *
     * @throws NullPointerException si un champ objet est {@code null}
     */
    public ProfilConsommation {
        Objects.requireNonNull(debut);
        Objects.requireNonNull(fin);
        appareils = List.copyOf(appareils);
        tarifs = List.copyOf(tarifs);
        pieces = List.copyOf(pieces);
        Objects.requireNonNull(serieHoraire);
    }

    /**
     * Retourne la durée de la période en jours, au moins 1 : on n'extrapole pas sur un mois
     * quelques heures d'observation.
     *
     * @return le nombre de jours (décimal)
     */
    public double jours() {
        return Math.max(1.0, Duration.between(debut, fin).toMinutes() / 1440.0);
    }

    /**
     * Estime ce que donnerait une valeur de la période sur un mois.
     *
     * @param valeurSurLaPeriode par exemple des kWh consommés pendant la période
     * @return la valeur ramenée à 30 jours
     */
    public double parMois(double valeurSurLaPeriode) {
        return valeurSurLaPeriode / jours() * JOURS_PAR_MOIS;
    }

    /**
     * Retourne l'énergie totale consommée par les appareils pendant la période.
     *
     * @return l'énergie en kWh
     */
    public double energieTotale() {
        return appareils.stream().mapToDouble(UsageAppareil::energieKwh).sum();
    }

    /**
     * Cherche l'état d'une pièce par son nom.
     *
     * @param nom le nom de la pièce
     * @return l'état, ou vide si la pièce n'existe pas
     */
    public Optional<EtatPiece> piece(String nom) {
        return pieces.stream().filter(p -> p.nom().equals(nom)).findFirst();
    }

    /**
     * Retourne le tarif choisi actuellement.
     *
     * @return son coût, ou vide si aucun tarif n'est marqué comme actuel
     */
    public Optional<CoutTarif> tarifActuel() {
        return tarifs.stream().filter(CoutTarif::actuel).findFirst();
    }
}
