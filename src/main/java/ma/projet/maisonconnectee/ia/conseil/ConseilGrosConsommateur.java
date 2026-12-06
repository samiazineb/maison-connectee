package ma.projet.maisonconnectee.ia.conseil;

import static ma.projet.maisonconnectee.ia.Formats.heures;
import static ma.projet.maisonconnectee.ia.Formats.kwh;
import static ma.projet.maisonconnectee.ia.Formats.pourcentage;

import java.util.Comparator;
import java.util.List;

import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.ProfilConsommation.UsageAppareil;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Categorie;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;

/**
 * Conseil « appareil gourmand » : l'appareil qui pèse le plus dans la consommation (T8.2).
 *
 * <p>Il s'applique si un appareil représente au moins 30 % de l'énergie et au moins 0,5 kWh par
 * jour. L'économie estimée est celle d'une heure de marche en moins par jour.
 */
final class ConseilGrosConsommateur implements Heuristique {

    static final double PART_MINIMALE = 0.30;
    static final double KWH_PAR_JOUR_MINIMAL = 0.5;

    @Override
    public List<Recommandation> appliquer(ProfilConsommation profil) {
        double total = profil.energieTotale();
        UsageAppareil gros = profil.appareils().stream()
                .max(Comparator.comparingDouble(UsageAppareil::energieKwh)).orElse(null);
        if (gros == null || total <= 0 || gros.puissanceW() <= 0) {
            return List.of();
        }
        double part = gros.energieKwh() / total;
        double kwhParJour = gros.energieKwh() / profil.jours();
        if (part < PART_MINIMALE || kwhParJour < KWH_PAR_JOUR_MINIMAL) {
            return List.of();
        }
        double kw = gros.puissanceW() / 1000;
        double heuresParJour = kwhParJour / kw;
        double heuresEnMoins = Math.min(1, heuresParJour);
        double kwhParMois = heuresEnMoins * kw * ProfilConsommation.JOURS_PAR_MOIS;

        String detail = "Cet appareil a consommé " + kwh(kwhParJour) + " par jour en moyenne (environ " + heures(heuresParJour)
                + " de marche par jour). Le faire fonctionner " + heures(heuresEnMoins)
                + " de moins par jour économiserait " + kwh(kwhParMois) + " par mois." + astuce(gros);
        return List.of(new Recommandation(Categorie.USAGE,
                "« " + gros.nom() + " » : " + pourcentage(part) + " de votre consommation", detail,
                kwhParMois, kwhParMois * profil.prixKwh(), Geste.AUCUN));
    }

    // Un conseil pratique selon le type d'appareil.
    private static String astuce(UsageAppareil appareil) {
        return switch (appareil.type()) {
            case CLIMATISEUR -> " Relevez de 1 ou 2 °C le seuil qui le déclenche (règle ou consigne) : il tournera moins longtemps.";
            case CHAUFFAGE -> " Baissez sa consigne de 1 ou 2 °C : il tournera moins longtemps.";
            case LAMPE, LAMPE_VARIABLE -> " Pensez à l'éteindre en quittant la pièce.";
            default -> "";
        };
    }
}
