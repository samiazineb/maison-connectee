package ma.projet.maisonconnectee.ia.conseil;

import static ma.projet.maisonconnectee.ia.Formats.duree;
import static ma.projet.maisonconnectee.ia.Formats.heures;
import static ma.projet.maisonconnectee.ia.Formats.kwh;
import static ma.projet.maisonconnectee.ia.Formats.puissance;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.ProfilConsommation.EtatPiece;
import ma.projet.maisonconnectee.ia.ProfilConsommation.UsageAppareil;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Categorie;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;

/**
 * Conseil « appareil allumé dans une pièce vide » (T8.2).
 *
 * <p>Pour une pièce équipée d'un capteur de mouvement : si aucun mouvement n'y a été détecté
 * depuis au moins 30 minutes, une lampe, un chauffage, une clim ou un ventilateur qui y
 * fonctionne travaille pour personne. Le conseil propose de l'éteindre tout de suite.
 */
final class ConseilPieceVide implements Heuristique {

    static final Duration VIDE_DEPUIS = Duration.ofMinutes(30);
    static final double HEURES_SIGNIFICATIVES = 0.5;
    static final Set<TypeAppareil> TYPES = EnumSet.of(TypeAppareil.LAMPE, TypeAppareil.LAMPE_VARIABLE,
            TypeAppareil.CHAUFFAGE, TypeAppareil.CLIMATISEUR, TypeAppareil.VENTILATEUR);

    @Override
    public List<Recommandation> appliquer(ProfilConsommation profil) {
        List<Recommandation> conseils = new ArrayList<>();
        for (UsageAppareil appareil : profil.appareils()) {
            EtatPiece piece = profil.piece(appareil.piece()).orElse(null);
            if (!appareil.allume() || !TYPES.contains(appareil.type()) || piece == null || !piece.surveillee()
                    || piece.sansMouvementDepuis().compareTo(VIDE_DEPUIS) < 0) {
                continue;
            }
            double kwhParHeure = appareil.puissanceW() / 1000;
            String detail = "Aucun mouvement dans la pièce « " + piece.nom() + " » depuis " + duree(piece.sansMouvementDepuis())
                    + ", mais l'appareil consomme " + puissance(appareil.puissanceW()) + ". L'éteindre économise "
                    + kwh(kwhParHeure) + " par heure.";
            // L'économie par mois se fonde sur ce qui s'est déjà produit : s'il vient juste d'être
            // allumé, on ne sait pas encore la chiffrer (le gain immédiat est donné par heure).
            double kwhParMois = 0;
            if (appareil.heuresPieceVide() >= HEURES_SIGNIFICATIVES) {
                detail += " Sur la période, il a déjà fonctionné " + heures(appareil.heuresPieceVide()) + " sans personne.";
                kwhParMois = profil.parMois(appareil.heuresPieceVide() * kwhParHeure);
            }
            conseils.add(new Recommandation(Categorie.PRESENCE, "« " + appareil.nom() + " » fonctionne dans une pièce vide",
                    detail, kwhParMois, kwhParMois * profil.prixKwh(), new Geste.Agir(Operation.ETEINDRE, List.of(appareil.nom()))));
        }
        return conseils;
    }
}
