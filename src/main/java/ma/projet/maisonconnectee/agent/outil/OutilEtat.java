package ma.projet.maisonconnectee.agent.outil;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResolveurCibles;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capteur.Capteur;

/**
 * Décrit l'état actuel de la maison ou d'une pièce : heure, appareils allumés, volets, porte,
 * puissance consommée (T9.1).
 */
public class OutilEtat implements OutilAgent {

    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("EEEE d MMMM, HH:mm", Locale.FRENCH);

    private final ResolveurCibles resolveur;
    private final Supplier<LocalDateTime> horloge;

    /**
     * Crée l'outil.
     *
     * @param resolveur pour retrouver la pièce demandée
     * @param horloge   l'heure simulée
     */
    public OutilEtat(ResolveurCibles resolveur, Supplier<LocalDateTime> horloge) {
        this.resolveur = resolveur;
        this.horloge = horloge;
    }

    @Override
    public String getId() {
        return "etat_maison";
    }

    @Override
    public String getDescription() {
        return "Donne l'heure simulée et l'état actuel de la maison ou d'une pièce : appareils allumés "
                + "(avec leurs réglages), volets ouverts ou fermés, porte verrouillée ou non, puissance consommée.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of(ParametreOutil.texte("piece", "Nom de la pièce. Absent = toute la maison.", false));
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        List<ElementMaison> zones = arguments.texte("piece").map(resolveur::zones).orElse(List.of(resolveur.getMaison()));
        List<Appareil> appareils = zones.stream().flatMap(z -> z.getAppareils().stream()).distinct().toList();

        List<String> lignes = new ArrayList<>();
        lignes.add("Il est " + horloge.get().format(FORMAT_HEURE) + " (heure simulée).");
        lignes.add("Zone : " + ResolveurCibles.noms(zones.stream().map(ElementMaison::getNom).toList()) + ".");

        List<String> allumes = appareils.stream()
                .filter(a -> !(a instanceof Capteur<?>) && a instanceof Allumable al && al.estAllume())
                .map(a -> a.getDetails().isEmpty() ? a.getNom() : a.getNom() + " (" + a.getDetails() + ")")
                .toList();
        lignes.add(allumes.isEmpty() ? "Aucun appareil allumé." : "Allumés : " + String.join(", ", allumes) + ".");

        List<Volet> volets = appareils.stream().filter(Volet.class::isInstance).map(Volet.class::cast).toList();
        if (!volets.isEmpty()) {
            List<String> ouverts = volets.stream().filter(v -> !v.estFerme())
                    .map(v -> v.getNom() + " (" + v.getNiveau() + " %)").toList();
            lignes.add(ouverts.isEmpty() ? "Tous les volets sont fermés."
                    : "Volets ouverts : " + String.join(", ", ouverts) + ".");
        }
        appareils.stream().filter(Serrure.class::isInstance).map(Serrure.class::cast).forEach(s ->
                lignes.add(s.getNom() + " : " + (s.estVerrouillee() ? "verrouillée." : "déverrouillée.")));

        double watts = appareils.stream().mapToDouble(Appareil::getPuissanceActuelle).sum();
        lignes.add(String.format(Locale.ROOT, "Puissance consommée en ce moment : %.0f W.", watts));
        return ResultatOutil.information(String.join("\n", lignes));
    }
}
