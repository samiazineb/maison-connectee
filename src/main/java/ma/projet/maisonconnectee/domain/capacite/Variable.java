package ma.projet.maisonconnectee.domain.capacite;

/**
 * Capacité d'un appareil dont on peut régler l'intensité sur une échelle de 0 à 100
 * (lampe à variateur, volet roulant, ventilateur...).
 */
public interface Variable {

    /** Niveau minimal accepté. */
    int NIVEAU_MIN = 0;

    /** Niveau maximal accepté. */
    int NIVEAU_MAX = 100;

    /**
     * Retourne le niveau actuel.
     *
     * @return un entier entre {@link #NIVEAU_MIN} et {@link #NIVEAU_MAX}
     */
    int getNiveau();

    /**
     * Change le niveau de l'appareil.
     *
     * @param niveau nouveau niveau, entre {@link #NIVEAU_MIN} et {@link #NIVEAU_MAX}
     * @throws IllegalArgumentException si le niveau est hors de l'intervalle
     */
    void setNiveau(int niveau);

    /**
     * Vérifie qu'un niveau est valide. Méthode <b>statique</b> d'interface : partagée par
     * toutes les classes qui implémentent {@code Variable}, sans dupliquer la vérification.
     *
     * @param niveau le niveau à vérifier
     * @return le niveau, inchangé s'il est valide
     * @throws IllegalArgumentException si le niveau est hors de l'intervalle
     */
    static int verifierNiveau(int niveau) {
        if (niveau < NIVEAU_MIN || niveau > NIVEAU_MAX) {
            throw new IllegalArgumentException(
                    "Le niveau doit être entre " + NIVEAU_MIN + " et " + NIVEAU_MAX + " : " + niveau);
        }
        return niveau;
    }
}
