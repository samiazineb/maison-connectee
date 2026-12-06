package ma.projet.maisonconnectee.ia;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Un pic anormal trouvé par un {@link DetecteurAnomalie} (T8.3).
 *
 * @param instant       le début de la tranche anormale
 * @param duree         la durée de la tranche (le pas de la série)
 * @param valeur        la valeur observée, par exemple 7.5 kWh
 * @param valeurNormale la valeur habituelle à ce moment-là, par exemple 1.5 kWh
 * @param score         la force de l'anomalie, selon la méthode du détecteur
 * @param gravite       modérée ou forte
 * @param explication   comment le score a été obtenu, par exemple « score z = 9.8 (seuil 3) »
 */
public record Anomalie(LocalDateTime instant, Duration duree, double valeur, double valeurNormale,
                       double score, Gravite gravite, String explication) {

    /** La force d'une anomalie. */
    public enum Gravite {
        /** Au-delà du seuil de détection. */
        MODEREE("modérée"),
        /** Au moins deux fois au-delà du seuil. */
        FORTE("forte");

        private final String libelle;

        Gravite(String libelle) {
            this.libelle = libelle;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    /**
     * Vérifie l'anomalie.
     *
     * @throws NullPointerException si l'instant, la durée, la gravité ou l'explication est {@code null}
     */
    public Anomalie {
        Objects.requireNonNull(instant, "L'instant est obligatoire");
        Objects.requireNonNull(duree, "La durée est obligatoire");
        Objects.requireNonNull(gravite, "La gravité est obligatoire");
        Objects.requireNonNull(explication, "L'explication est obligatoire");
    }

    /**
     * Retourne l'excès par rapport à l'habitude.
     *
     * @return valeur observée − valeur normale
     */
    public double ecart() {
        return valeur - valeurNormale;
    }

    /**
     * Retourne la fin de la tranche anormale.
     *
     * @return instant + durée
     */
    public LocalDateTime fin() {
        return instant.plus(duree);
    }
}
