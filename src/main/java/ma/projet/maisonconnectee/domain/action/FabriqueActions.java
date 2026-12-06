package ma.projet.maisonconnectee.domain.action;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleFunction;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.capacite.Reglable;
import ma.projet.maisonconnectee.domain.capacite.Variable;

/**
 * Liste les actions possibles sur une cible (un appareil, une pièce ou la maison) et sait les
 * créer (T5.3).
 *
 * <p>Elle sert au créateur de scénarios de l'interface : on choisit une cible, la fabrique
 * propose seulement ce qui a du sens pour elle (on ne propose pas « Ouvrir » pour une lampe,
 * ni « Régler la consigne » pour un volet). Elle pourra aussi servir de catalogue d'actions à
 * l'assistant IA (phase 9).
 */
public final class FabriqueActions {

    private FabriqueActions() {
        // Classe utilitaire.
    }

    /**
     * Le réglage numérique demandé par certaines actions (niveau en %, consigne en °C).
     *
     * @param min    valeur minimale
     * @param max    valeur maximale
     * @param defaut valeur proposée au départ
     * @param pas    pas de réglage
     * @param unite  unité affichée
     */
    public record Parametre(double min, double max, double defaut, double pas, String unite) {
    }

    /**
     * Une action proposable : son libellé, son éventuel paramètre, et de quoi la créer.
     *
     * @param libelle   texte affiché, par exemple {@code "Éteindre"} ou {@code "Régler l'intensité"}
     * @param parametre le réglage demandé, ou {@code null} si l'action n'en a pas
     * @param createur  crée l'action à partir de la valeur choisie (ignorée sans paramètre)
     */
    public record ModeleAction(String libelle, Parametre parametre, DoubleFunction<Action> createur) {

        /**
         * Indique si l'action demande une valeur.
         *
         * @return {@code true} si un paramètre est nécessaire
         */
        public boolean avecParametre() {
            return parametre != null;
        }

        /**
         * Crée l'action.
         *
         * @param valeur la valeur choisie (ignorée si l'action n'a pas de paramètre)
         * @return la nouvelle action
         */
        public Action creer(double valeur) {
            return createur.apply(valeur);
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    /**
     * Liste les actions possibles sur une cible.
     *
     * @param cible un appareil, une pièce ou la maison
     * @return les actions possibles, dans un ordre stable ; vide si aucune
     */
    public static List<ModeleAction> actionsPossibles(ElementMaison cible) {
        Objects.requireNonNull(cible, "La cible est obligatoire");
        List<ModeleAction> resultat = new ArrayList<>();
        if (cible instanceof Appareil appareil) {
            for (Operation operation : Operation.values()) {
                if (operation.sAppliqueA(appareil)) {
                    resultat.add(new ModeleAction(operation.getVerbe(), null,
                            v -> new ActionAppareil(appareil, operation)));
                }
            }
            if (appareil instanceof Variable variable) {
                resultat.add(new ModeleAction("Régler le niveau",
                        new Parametre(0, 100, variable.getNiveau(), 5, "%"),
                        v -> niveau((Appareil & Variable) appareil, (int) Math.round(v))));
            }
            if (appareil instanceof Reglable reglable) {
                resultat.add(new ModeleAction("Régler la consigne",
                        new Parametre(reglable.getValeurMin(), reglable.getValeurMax(), reglable.getValeurCible(),
                                0.5, reglable.getUnite()),
                        v -> consigne((Appareil & Reglable) appareil, v)));
            }
        } else {
            // Une zone (pièce ou maison) : opérations groupées, seulement si un appareil est concerné.
            ajouterSiUtile(resultat, cible, "Allumer les lampes", Operation.ALLUMER, TypeAppareil.LAMPE, TypeAppareil.LAMPE_VARIABLE);
            ajouterSiUtile(resultat, cible, "Éteindre les lampes", Operation.ETEINDRE, TypeAppareil.LAMPE, TypeAppareil.LAMPE_VARIABLE);
            ajouterSiUtile(resultat, cible, "Ouvrir les volets", Operation.OUVRIR, TypeAppareil.VOLET);
            ajouterSiUtile(resultat, cible, "Fermer les volets", Operation.FERMER, TypeAppareil.VOLET);
            ajouterSiUtile(resultat, cible, "Éteindre le chauffage et la clim", Operation.ETEINDRE,
                    TypeAppareil.CHAUFFAGE, TypeAppareil.CLIMATISEUR);
            ajouterSiUtile(resultat, cible, "Tout éteindre", Operation.ETEINDRE);
        }
        return resultat;
    }

    private static void ajouterSiUtile(List<ModeleAction> liste, ElementMaison zone, String libelle,
                                       Operation operation, TypeAppareil... types) {
        List<TypeAppareil> voulus = List.of(types);
        boolean utile = zone.getAppareils().stream()
                .anyMatch(a -> (voulus.isEmpty() || voulus.contains(a.getType())) && operation.sAppliqueA(a));
        if (utile) {
            liste.add(new ModeleAction(libelle, null, v -> new ActionZone(zone, operation, types)));
        }
    }

    // Méthodes génériques : elles « capturent » le type intersection Appareil & Variable.
    private static <A extends Appareil & Variable> Action niveau(A appareil, int niveau) {
        return new ReglerNiveauAction<>(appareil, niveau);
    }

    private static <A extends Appareil & Reglable> Action consigne(A appareil, double consigne) {
        return new ReglerConsigneAction<>(appareil, consigne);
    }
}
