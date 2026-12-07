package ma.projet.maisonconnectee.domain.action;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Applique une {@link Operation} à tous les appareils compatibles d'une zone : une pièce ou
 * toute la maison (T5.1). Exemples : « Éteindre les lampes de la maison », « Fermer les volets
 * de la chambre ».
 *
 * <p>La zone est un {@link ElementMaison} (pattern Composite, T1.5) : la même classe marche
 * pour une pièce et pour la maison entière. Les appareils sont recherchés <b>au moment de
 * l'exécution</b> : une lampe ajoutée plus tard sera bien concernée.
 */
public class ActionZone implements Action {

    private final ElementMaison zone;
    private final Operation operation;
    private final Set<TypeAppareil> types;

    /**
     * Crée l'action pour certains types d'appareils seulement.
     *
     * @param zone      la pièce ou la maison
     * @param operation l'opération à faire
     * @param types     les types concernés (par exemple LAMPE et LAMPE_VARIABLE) ; si aucun
     *                  type n'est donné, tous les appareils compatibles sont concernés
     */
    public ActionZone(ElementMaison zone, Operation operation, TypeAppareil... types) {
        this.zone = Objects.requireNonNull(zone, "La zone est obligatoire");
        this.operation = Objects.requireNonNull(operation, "L'opération est obligatoire");
        this.types = types.length == 0 ? EnumSet.allOf(TypeAppareil.class) : EnumSet.of(types[0], types);
    }

    @Override
    public void executer() {
        for (Appareil appareil : getAppareilsVises()) {
            operation.appliquer(appareil);
        }
    }

    /** Les appareils compatibles de la zone, cherchés maintenant (une lampe ajoutée plus tard compte aussi). */
    @Override
    public Set<Appareil> getAppareilsVises() {
        return zone.getAppareils().stream()
                .filter(appareil -> types.contains(appareil.getType()) && operation.sAppliqueA(appareil))
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new),
                        Collections::unmodifiableSet));
    }

    @Override
    public String decrire() {
        String quoi;
        if (types.size() == TypeAppareil.values().length) {
            quoi = "tout";
        } else {
            quoi = types.stream().map(TypeAppareil::getLibelle).map(String::toLowerCase)
                    .collect(Collectors.joining(", "));
        }
        return operation.getVerbe() + " : " + quoi + " (" + zone.getNom() + ")";
    }

    /**
     * Retourne la zone visée : une pièce ou la maison entière (utile pour la sauvegarde, T11.1).
     *
     * @return la zone
     */
    public ElementMaison getZone() {
        return zone;
    }

    /**
     * Retourne l'opération appliquée à chaque appareil de la zone.
     *
     * @return l'opération
     */
    public Operation getOperation() {
        return operation;
    }

    /**
     * Retourne les types d'appareils concernés.
     *
     * @return une copie non modifiable des types
     */
    public Set<TypeAppareil> getTypes() {
        return Collections.unmodifiableSet(EnumSet.copyOf(types));
    }

    @Override
    public String toString() {
        return decrire();
    }
}
