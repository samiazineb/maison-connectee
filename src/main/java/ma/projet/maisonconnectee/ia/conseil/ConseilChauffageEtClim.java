package ma.projet.maisonconnectee.ia.conseil;

import static ma.projet.maisonconnectee.ia.Formats.heures;
import static ma.projet.maisonconnectee.ia.Formats.kwh;

import java.util.List;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.ProfilConsommation.UsageAppareil;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Categorie;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;

/**
 * Conseil « chauffage et climatisation en même temps » (T8.2).
 *
 * <p>Si un chauffage et un climatiseur ont fonctionné ensemble au moins une heure sur la période,
 * l'un défait le travail de l'autre. L'énergie gaspillée est estimée par la puissance du plus
 * petit des deux pendant ces heures.
 */
final class ConseilChauffageEtClim implements Heuristique {

    static final double HEURES_MINIMALES = 1.0;

    @Override
    public List<Recommandation> appliquer(ProfilConsommation profil) {
        double heuresCommunes = profil.heuresChauffageEtClim();
        if (heuresCommunes < HEURES_MINIMALES) {
            return List.of();
        }
        double puissanceChauffage = puissanceMinimale(profil, TypeAppareil.CHAUFFAGE);
        double puissanceClim = puissanceMinimale(profil, TypeAppareil.CLIMATISEUR);
        double kwhGaspilles = heuresCommunes * Math.min(puissanceChauffage, puissanceClim) / 1000;
        double kwhParMois = profil.parMois(kwhGaspilles);
        String detail = "Ils ont fonctionné ensemble pendant " + heures(heuresCommunes)
                + " sur la période : l'un défait le travail de l'autre (environ " + kwh(kwhGaspilles)
                + " perdus). Choisissez l'un ou l'autre selon la saison.";
        return List.of(new Recommandation(Categorie.CHAUFFAGE_CLIM, "Chauffage et climatisation en même temps",
                detail, kwhParMois, kwhParMois * profil.prixKwh(), Geste.AUCUN));
    }

    // La plus petite puissance parmi les appareils de ce type qui ont fonctionné.
    private static double puissanceMinimale(ProfilConsommation profil, TypeAppareil type) {
        return profil.appareils().stream()
                .filter(a -> a.type() == type && a.energieKwh() > 0)
                .mapToDouble(UsageAppareil::puissanceW).min().orElse(0);
    }
}
