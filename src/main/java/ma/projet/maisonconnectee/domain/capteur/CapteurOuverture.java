package ma.projet.maisonconnectee.domain.capteur;

import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Capteur d'ouverture d'une porte ou d'une fenêtre (T1.4).
 */
public class CapteurOuverture extends CapteurBinaire {

    /**
     * Crée un capteur qui indique « fermé » au départ.
     *
     * @param nom   nom affiché, par exemple {@code "Fenêtre de la cuisine"}
     */
    public CapteurOuverture(String nom) {
        super(nom, TypeAppareil.CAPTEUR_OUVERTURE.getPuissanceParDefaut(), "ouvert", "fermé");
    }

    @Override
    public TypeAppareil getType() {
        return TypeAppareil.CAPTEUR_OUVERTURE;
    }

    /**
     * Indique si la porte ou la fenêtre est ouverte.
     *
     * @return {@code true} si elle est ouverte
     */
    public boolean estOuvert() {
        return getMesure();
    }
}
