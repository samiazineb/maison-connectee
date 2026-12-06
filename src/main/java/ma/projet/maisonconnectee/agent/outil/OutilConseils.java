package ma.projet.maisonconnectee.agent.outil;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.ia.AnalyseImpossibleException;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.ServiceIA;

/**
 * Donne les meilleurs conseils d'économie d'énergie, calculés par l'IA analytique de la phase 8
 * (T9.1).
 */
public class OutilConseils implements OutilAgent {

    private static final int NOMBRE_CONSEILS = 3;

    private final ServiceIA ia;
    private final Supplier<Tarif> tarif;
    private final Supplier<LocalDateTime> horloge;

    /**
     * Crée l'outil.
     *
     * @param ia      l'IA analytique
     * @param tarif   le tarif choisi
     * @param horloge l'heure simulée
     */
    public OutilConseils(ServiceIA ia, Supplier<Tarif> tarif, Supplier<LocalDateTime> horloge) {
        this.ia = ia;
        this.tarif = tarif;
        this.horloge = horloge;
    }

    @Override
    public String getId() {
        return "conseils_economie";
    }

    @Override
    public String getDescription() {
        return "Donne les meilleurs conseils pour économiser l'énergie, avec l'économie estimée par mois, "
                + "d'après la consommation observée.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of();
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        List<Recommandation> conseils;
        try {
            conseils = ia.recommandations(horloge.get(), tarif.get());
        } catch (AnalyseImpossibleException e) {
            return ResultatOutil.information("Pas encore assez de données pour donner des conseils : " + e.getMessage());
        }
        if (conseils.isEmpty()) {
            return ResultatOutil.information("Aucun conseil pour l'instant : la consommation est raisonnable.");
        }
        StringBuilder texte = new StringBuilder();
        conseils.stream().limit(NOMBRE_CONSEILS).forEach(c -> texte.append(String.format(Locale.ROOT,
                "• %s — %s (économie ≈ %.2f MAD/mois)%n", c.titre(), c.detail(), c.economieMadMois())));
        return ResultatOutil.information(texte.toString().strip());
    }
}
