package ma.projet.maisonconnectee.ia;

import java.util.List;
import java.util.Objects;

import ma.projet.maisonconnectee.domain.action.Operation;

/**
 * Un conseil d'économie d'énergie proposé par un {@link Recommandeur} (T8.2).
 *
 * <p>Comme les autres résultats de l'IA, c'est une simple donnée : le geste conseillé est décrit
 * (« éteindre telle lampe », « choisir tel tarif »), et c'est l'interface graphique qui
 * l'exécute si l'utilisateur clique sur le bouton.
 *
 * @param categorie       le thème du conseil
 * @param titre           le conseil en une ligne
 * @param detail          l'explication chiffrée
 * @param economieKwhMois l'économie estimée en kWh par mois (0 si on ne peut pas l'estimer)
 * @param economieMadMois l'économie estimée en MAD par mois (0 si on ne peut pas l'estimer)
 * @param geste           ce que l'application peut faire tout de suite pour appliquer le conseil
 */
public record Recommandation(Categorie categorie, String titre, String detail,
                             double economieKwhMois, double economieMadMois, Geste geste) {

    /** Les thèmes des conseils, avec le symbole affiché dans leur pastille. */
    public enum Categorie {
        /** Un appareil qui pèse lourd dans la facture. */
        USAGE("Usage", "⚡"),
        /** Le choix du tarif et les heures creuses. */
        TARIF("Tarif", "◷"),
        /** Les lampes allumées pour rien. */
        ECLAIRAGE("Éclairage", "☀"),
        /** Le chauffage et la climatisation. */
        CHAUFFAGE_CLIM("Chauffage et clim", "❄"),
        /** Un appareil qui fonctionne dans une pièce vide. */
        PRESENCE("Présence", "◉");

        private final String libelle;
        private final String symbole;

        Categorie(String libelle, String symbole) {
            this.libelle = libelle;
            this.symbole = symbole;
        }

        /**
         * Retourne le nom du thème.
         *
         * @return par exemple « Éclairage »
         */
        public String getLibelle() {
            return libelle;
        }

        /**
         * Retourne le symbole affiché dans la pastille du conseil.
         *
         * @return un caractère
         */
        public String getSymbole() {
            return symbole;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    /**
     * Ce que l'application peut faire tout de suite pour appliquer un conseil.
     *
     * <p>Interface <b>scellée</b> ({@code sealed}) : seuls les trois gestes ci-dessous existent.
     * L'interface graphique les traite avec un {@code switch} sur leur type, et le compilateur
     * vérifie qu'aucun cas n'est oublié.
     */
    public sealed interface Geste permits Geste.Aucun, Geste.Agir, Geste.ChoisirTarif {

        /** Aucun geste automatique : le conseil se suit à la main. */
        Geste AUCUN = new Aucun();

        /** Pas de geste automatique. */
        record Aucun() implements Geste {
        }

        /**
         * Appliquer une opération à des appareils, par exemple éteindre deux lampes.
         *
         * @param operation l'opération à appliquer
         * @param appareils les noms des appareils concernés
         */
        record Agir(Operation operation, List<String> appareils) implements Geste {

            /**
             * Vérifie le geste.
             *
             * @throws NullPointerException     si l'opération ou la liste est {@code null}
             * @throws IllegalArgumentException si la liste est vide
             */
            public Agir {
                Objects.requireNonNull(operation, "L'opération est obligatoire");
                appareils = List.copyOf(appareils);
                if (appareils.isEmpty()) {
                    throw new IllegalArgumentException("Il faut au moins un appareil");
                }
            }
        }

        /**
         * Choisir un autre tarif d'électricité.
         *
         * @param tarif le nom du tarif conseillé
         */
        record ChoisirTarif(String tarif) implements Geste {

            /**
             * Vérifie le geste.
             *
             * @throws NullPointerException si le nom est {@code null}
             */
            public ChoisirTarif {
                Objects.requireNonNull(tarif, "Le tarif est obligatoire");
            }
        }
    }

    /**
     * Vérifie le conseil.
     *
     * @throws NullPointerException     si un champ objet est {@code null}
     * @throws IllegalArgumentException si une économie est négative
     */
    public Recommandation {
        Objects.requireNonNull(categorie, "La catégorie est obligatoire");
        Objects.requireNonNull(titre, "Le titre est obligatoire");
        Objects.requireNonNull(detail, "Le détail est obligatoire");
        Objects.requireNonNull(geste, "Le geste est obligatoire (Geste.AUCUN s'il n'y en a pas)");
        if (economieKwhMois < 0 || economieMadMois < 0) {
            throw new IllegalArgumentException("Une économie ne peut pas être négative");
        }
    }

    /**
     * Indique si le conseil peut être appliqué tout de suite depuis l'application.
     *
     * @return {@code true} s'il propose un geste
     */
    public boolean aUnGeste() {
        return !(geste instanceof Geste.Aucun);
    }
}
