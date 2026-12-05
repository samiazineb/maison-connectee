package ma.projet.maisonconnectee.domain;

/**
 * État de fonctionnement d'un appareil (T1.2).
 *
 * <p>On utilise une {@code enum} plutôt qu'un {@code boolean} : le code est plus lisible
 * ({@code EtatAppareil.ALLUME} au lieu de {@code true}) et on pourra ajouter un état plus
 * tard (par exemple {@code EN_PANNE}) sans casser le reste du programme.
 */
public enum EtatAppareil {

    /** L'appareil fonctionne et consomme sa puissance nominale. */
    ALLUME("allumé"),

    /** L'appareil est à l'arrêt et ne consomme rien. */
    ETEINT("éteint");

    private final String libelle;

    EtatAppareil(String libelle) {
        this.libelle = libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
