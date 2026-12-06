package ma.projet.maisonconnectee.agent.outil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.ArgumentInvalideException;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.agent.Texte;
import ma.projet.maisonconnectee.consommation.BilanCout;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Periode;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.domain.Maison;

/**
 * Donne la consommation d'électricité et son coût sur une période, avec les appareils et les
 * pièces qui consomment le plus (T9.1). S'appuie sur l'historique de la phase 7.
 */
public class OutilConsommation implements OutilAgent {

    private final Maison maison;
    private final HistoriqueConsommation historique;
    private final Supplier<Tarif> tarif;
    private final Supplier<LocalDateTime> horloge;

    /**
     * Crée l'outil.
     *
     * @param maison     la maison (pour la puissance actuelle)
     * @param historique l'historique de consommation
     * @param tarif      le tarif choisi
     * @param horloge    l'heure simulée
     */
    public OutilConsommation(Maison maison, HistoriqueConsommation historique, Supplier<Tarif> tarif,
                             Supplier<LocalDateTime> horloge) {
        this.maison = maison;
        this.historique = historique;
        this.tarif = tarif;
        this.horloge = horloge;
    }

    @Override
    public String getId() {
        return "consommation";
    }

    @Override
    public String getDescription() {
        return "Donne l'énergie consommée (kWh) et son coût (MAD) sur une période, la puissance actuelle, "
                + "et les appareils et pièces qui consomment le plus.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of(ParametreOutil.choix("periode", "La période. Par défaut : aujourdhui.", false,
                Arrays.stream(Periode.values()).map(OutilConsommation::idPeriode).toList()));
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        Periode periode = arguments.texte("periode").map(OutilConsommation::periode).orElse(Periode.AUJOURDHUI);
        LocalDateTime maintenant = horloge.get();
        LocalDateTime debut = periode.debut(maintenant);
        if (debut.isBefore(historique.getOrigine())) {
            debut = historique.getOrigine();
        }
        LocalDateTime fin = maintenant.plusSeconds(1);
        Tarif tarifActuel = tarif.get();
        BilanCout bilan = historique.bilan(debut, fin, tarifActuel);

        List<String> lignes = new ArrayList<>();
        lignes.add(String.format(Locale.ROOT, "%s : %.2f kWh, soit %.2f MAD (%s).", periode.getLibelle(),
                bilan.energie(), bilan.cout(), tarifActuel.getNom().toLowerCase(Locale.ROOT)));
        lignes.add(String.format(Locale.ROOT, "Puissance en ce moment : %.0f W.", maison.getPuissanceActuelle()));

        List<String> appareils = historique.parAppareil(debut, fin).entrySet().stream()
                .filter(e -> e.getValue() > 0.0005).limit(3)
                .map(e -> String.format(Locale.ROOT, "%s %.2f kWh", e.getKey().getNom(), e.getValue()))
                .toList();
        if (!appareils.isEmpty()) {
            lignes.add("Plus gros consommateurs : " + String.join(", ", appareils) + ".");
        }
        Map<String, Double> pieces = historique.parPiece(debut, fin);
        pieces.entrySet().stream().findFirst().filter(e -> bilan.energie() > 0).ifPresent(e -> lignes.add(String.format(
                Locale.ROOT, "Pièce la plus gourmande : %s (%.0f %% du total).", e.getKey(), 100 * e.getValue() / bilan.energie())));
        if (bilan.energie() == 0) {
            lignes.add("Rien n'est encore enregistré sur cette période : lancez le temps (bouton ▶).");
        }
        return ResultatOutil.information(String.join("\n", lignes));
    }

    /**
     * L'identifiant d'une période dans les appels d'outils.
     *
     * @param periode la période
     * @return par exemple {@code "aujourdhui"} ou {@code "sept_jours"}
     */
    public static String idPeriode(Periode periode) {
        return periode.name().toLowerCase(Locale.ROOT);
    }

    private static Periode periode(String texte) {
        String cherche = Texte.normaliser(texte).replace(' ', '_');
        return Arrays.stream(Periode.values())
                .filter(p -> idPeriode(p).equals(cherche) || Texte.normaliser(p.getLibelle()).replace(' ', '_').equals(cherche))
                .findFirst()
                .orElseThrow(() -> new ArgumentInvalideException("Période inconnue : « " + texte + " »"));
    }
}
