package ma.projet.maisonconnectee.ui.modele;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;

/**
 * Calcule les indicateurs affichés sur le tableau de bord (T3.3).
 *
 * <p>Ce calcul est séparé de l'affichage : c'est du Java pur, sans JavaFX, qu'on peut tester
 * facilement. Chaque appel relit la maison : les valeurs sont toujours à jour.
 */
public class IndicateursMaison {

    private final Maison maison;

    /**
     * Crée le calculateur d'indicateurs d'une maison.
     *
     * @param maison la maison observée
     */
    public IndicateursMaison(Maison maison) {
        this.maison = maison;
    }

    /**
     * Compte les appareils allumés.
     *
     * @return le nombre d'appareils {@link Allumable} actuellement allumés
     */
    public long nombreAllumes() {
        return maison.getAppareils(Allumable.class).stream().filter(Allumable::estAllume).count();
    }

    /**
     * Compte les appareils qu'on peut allumer ou éteindre.
     *
     * @return le nombre d'appareils {@link Allumable}
     */
    public int nombrePilotables() {
        return maison.getAppareils(Allumable.class).size();
    }

    /**
     * Retourne les appareils allumés, du plus gourmand au moins gourmand.
     *
     * @return une liste non modifiable
     */
    public List<Appareil> appareilsAllumes() {
        return maison.getAppareils().stream()
                .filter(a -> a instanceof Allumable al && al.estAllume())
                .sorted(Comparator.comparingDouble(Appareil::getPuissanceActuelle).reversed())
                .toList();
    }

    /**
     * Retourne la puissance consommée en ce moment par toute la maison.
     *
     * @return la puissance en watts
     */
    public double puissanceActuelle() {
        return maison.getPuissanceActuelle();
    }

    /**
     * Calcule la moyenne des capteurs de température intérieurs.
     *
     * @return la température moyenne en °C, ou vide s'il n'y a aucun capteur
     */
    public OptionalDouble temperatureMoyenne() {
        return maison.getAppareils(CapteurTemperature.class).stream()
                .mapToDouble(CapteurTemperature::getMesure)
                .average();
    }

    /**
     * Retourne l'énergie consommée depuis le début de la simulation.
     *
     * @return l'énergie en kWh
     */
    public double energieConsommee() {
        return maison.getEnergieConsommee();
    }

    /**
     * Calcule le coût de l'énergie consommée depuis le début de la simulation.
     *
     * @param prixKwh le prix d'un kWh
     * @return le coût, dans la même monnaie que le prix
     */
    public double cout(double prixKwh) {
        return energieConsommee() * prixKwh;
    }

    /**
     * Retourne la puissance actuelle de chaque pièce, dans l'ordre de la maison.
     *
     * @return une table pièce → puissance en watts
     */
    public Map<Piece, Double> puissanceParPiece() {
        Map<Piece, Double> resultat = new LinkedHashMap<>();
        for (Piece piece : maison.getPieces()) {
            resultat.put(piece, piece.getPuissanceActuelle());
        }
        return resultat;
    }

    /**
     * Donne une appréciation du confort selon la température.
     *
     * @param temperature la température en °C
     * @return « un peu frais », « confort optimal » ou « un peu chaud »
     */
    public static String confort(double temperature) {
        if (temperature < 18) {
            return Messages.t("confort.frais");
        }
        if (temperature > 24) {
            return Messages.t("confort.chaud");
        }
        return Messages.t("confort.optimal");
    }
}
