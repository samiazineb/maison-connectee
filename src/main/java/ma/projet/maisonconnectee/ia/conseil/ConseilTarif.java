package ma.projet.maisonconnectee.ia.conseil;

import static ma.projet.maisonconnectee.ia.Formats.duree;
import static ma.projet.maisonconnectee.ia.Formats.mad;
import static ma.projet.maisonconnectee.ia.Formats.pourcentage;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;

import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.ProfilConsommation.CoutTarif;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Categorie;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;

/**
 * Conseil sur le tarif d'électricité (T8.2), à partir des coûts de la phase 7.
 *
 * <ul>
 *   <li>si un autre tarif aurait coûté moins cher sur la période : le conseiller (au moins
 *       0,50 MAD d'économie par mois) ;</li>
 *   <li>si le tarif actuel est déjà le meilleur et qu'il a des heures creuses peu utilisées
 *       (moins de 25 % de l'énergie) : conseiller d'y décaler des usages.</li>
 * </ul>
 */
final class ConseilTarif implements Heuristique {

    static final double ECONOMIE_MINIMALE_MAD_MOIS = 0.5;
    static final double PART_CREUSES_FAIBLE = 0.25;
    static final double KWH_PAR_JOUR_MINIMAL = 1.0;

    @Override
    public List<Recommandation> appliquer(ProfilConsommation profil) {
        CoutTarif actuel = profil.tarifActuel().orElse(null);
        double total = profil.energieTotale();
        if (actuel == null || profil.tarifs().size() < 2 || total <= 0) {
            return List.of();
        }
        CoutTarif meilleur = profil.tarifs().stream().min(Comparator.comparingDouble(CoutTarif::cout)).orElseThrow();
        if (meilleur.cout() < actuel.cout() && !meilleur.nom().equals(actuel.nom())) {
            return changerDeTarif(profil, actuel, meilleur);
        }
        return decalerVersHeuresCreuses(profil, actuel, total);
    }

    private static List<Recommandation> changerDeTarif(ProfilConsommation profil, CoutTarif actuel, CoutTarif meilleur) {
        double economie = actuel.cout() - meilleur.cout();
        double parMois = profil.parMois(economie);
        if (parMois < ECONOMIE_MINIMALE_MAD_MOIS) {
            return List.of();
        }
        String detail = "Sur la période analysée (" + duree(Duration.between(profil.debut(), profil.fin())) + "), vous auriez payé "
                + mad(meilleur.cout()) + " au lieu de " + mad(actuel.cout()) + " (−" + pourcentage(economie / actuel.cout())
                + "), soit environ " + mad(parMois) + " de moins par mois. Prix : " + meilleur.description() + ".";
        return List.of(new Recommandation(Categorie.TARIF, "Passez au tarif « " + meilleur.nom() + " »", detail,
                0, parMois, new Geste.ChoisirTarif(meilleur.nom())));
    }

    private static List<Recommandation> decalerVersHeuresCreuses(ProfilConsommation profil, CoutTarif actuel, double total) {
        double energiePleines = total - actuel.energieCreuses();
        if (actuel.energieCreuses() <= 0 || energiePleines <= 0 || total / profil.jours() < KWH_PAR_JOUR_MINIMAL) {
            return List.of(); // pas d'heures creuses dans ce tarif, ou trop peu de consommation
        }
        double part = actuel.energieCreuses() / total;
        double prixCreuses = actuel.coutCreuses() / actuel.energieCreuses();
        double prixPleines = (actuel.cout() - actuel.coutCreuses()) / energiePleines;
        double gainParKwh = prixPleines - prixCreuses;
        if (part >= PART_CREUSES_FAIBLE || gainParKwh < 0.01) {
            return List.of();
        }
        double parMois = gainParKwh * ProfilConsommation.JOURS_PAR_MOIS; // 1 kWh décalé chaque jour
        String detail = "Seulement " + pourcentage(part) + " de votre énergie est consommée en heures creuses, où le kWh coûte "
                + mad(prixCreuses) + " au lieu de " + mad(prixPleines) + ". Décaler 1 kWh par jour vers ces heures "
                + "(sèche-serviettes, machine…) économiserait " + mad(parMois) + " par mois.";
        return List.of(new Recommandation(Categorie.TARIF, "Décalez des usages en heures creuses", detail,
                0, parMois, Geste.AUCUN));
    }
}
