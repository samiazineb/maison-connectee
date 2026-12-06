package ma.projet.maisonconnectee.ia.conseil;

import static ma.projet.maisonconnectee.ia.Formats.heures;
import static ma.projet.maisonconnectee.ia.Formats.kwh;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.ProfilConsommation.UsageAppareil;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Categorie;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;

/**
 * Conseil « lampes allumées en plein jour » (T8.2).
 *
 * <p>Une lampe qui reste allumée en moyenne au moins 1 h 30 par jour entre 9 h et 17 h éclaire
 * pour rien : il fait jour. Les lampes concernées sont regroupées dans un seul conseil. En pleine
 * journée, le conseil propose de les éteindre tout de suite.
 */
final class ConseilEclairage implements Heuristique {

    static final double HEURES_PAR_JOUR_MINIMALES = 1.5;
    private static final int DEBUT_PLEIN_JOUR = ProfilConsommation.DEBUT_PLEIN_JOUR;
    private static final int FIN_PLEIN_JOUR = ProfilConsommation.FIN_PLEIN_JOUR;
    private static final int LAMPES_CITEES = 3;

    @Override
    public List<Recommandation> appliquer(ProfilConsommation profil) {
        List<UsageAppareil> lampes = profil.appareils().stream()
                .filter(a -> a.type() == TypeAppareil.LAMPE || a.type() == TypeAppareil.LAMPE_VARIABLE)
                .filter(a -> a.heuresPleinJour() / profil.jours() >= HEURES_PAR_JOUR_MINIMALES)
                .sorted(Comparator.comparingDouble(UsageAppareil::heuresPleinJour).reversed())
                .toList();
        if (lampes.isEmpty()) {
            return List.of();
        }
        double kwhParMois = lampes.stream()
                .mapToDouble(l -> profil.parMois(l.heuresPleinJour() * l.puissanceW() / 1000)).sum();
        String liste = lampes.stream().limit(LAMPES_CITEES)
                .map(l -> "« " + l.nom() + " » " + heures(l.heuresPleinJour() / profil.jours()) + " par jour")
                .collect(Collectors.joining(", "));
        if (lampes.size() > LAMPES_CITEES) {
            liste += "…";
        }
        String titre = lampes.size() == 1 ? "« " + lampes.get(0).nom() + " » reste allumée en plein jour"
                : lampes.size() + " lampes restent allumées en plein jour";
        String detail = "Entre " + DEBUT_PLEIN_JOUR + " h et " + FIN_PLEIN_JOUR + " h, en moyenne : " + liste
                + ". Éteindre quand il fait jour économiserait " + kwh(kwhParMois) + " par mois.";
        return List.of(new Recommandation(Categorie.ECLAIRAGE, titre, detail, kwhParMois,
                kwhParMois * profil.prixKwh(), geste(profil, lampes)));
    }

    // En pleine journée, on propose d'éteindre celles qui sont allumées en ce moment.
    private static Geste geste(ProfilConsommation profil, List<UsageAppareil> lampes) {
        int heure = profil.fin().getHour();
        List<String> allumees = lampes.stream().filter(UsageAppareil::allume).map(UsageAppareil::nom).toList();
        if (heure < DEBUT_PLEIN_JOUR || heure >= FIN_PLEIN_JOUR || allumees.isEmpty()) {
            return Geste.AUCUN;
        }
        return new Geste.Agir(Operation.ETEINDRE, allumees);
    }
}
