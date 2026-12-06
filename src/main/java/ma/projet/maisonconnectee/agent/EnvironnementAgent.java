package ma.projet.maisonconnectee.agent;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.ia.ServiceIA;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;

/**
 * Tout ce que les outils de l'agent peuvent consulter ou commander (T9.1).
 *
 * <p>Le package {@code agent} ne dépend pas de l'interface graphique : on lui donne seulement
 * les objets dont il a besoin. L'heure et le tarif sont des {@link Supplier} : ils changent
 * pendant que l'application tourne, l'agent lit donc toujours la valeur du moment.
 *
 * @param maison     la maison
 * @param scenarios  les scénarios (phase 5)
 * @param historique l'historique de consommation (phase 7)
 * @param tarif      le tarif choisi (phase 7)
 * @param horloge    l'heure simulée
 * @param ia         l'IA analytique (phase 8), ou {@code null} si elle n'est pas disponible
 */
public record EnvironnementAgent(Maison maison, GestionnaireScenarios scenarios, HistoriqueConsommation historique,
                                 Supplier<Tarif> tarif, Supplier<LocalDateTime> horloge, ServiceIA ia) {

    /** Vérifie les objets obligatoires. */
    public EnvironnementAgent {
        Objects.requireNonNull(maison);
        Objects.requireNonNull(scenarios);
        Objects.requireNonNull(historique);
        Objects.requireNonNull(tarif);
        Objects.requireNonNull(horloge);
    }

    /**
     * Retourne l'IA analytique, si elle est disponible.
     *
     * @return l'IA, ou vide
     */
    public Optional<ServiceIA> serviceIA() {
        return Optional.ofNullable(ia);
    }
}
