package ma.projet.maisonconnectee.ia.conseil;

import static ma.projet.maisonconnectee.ia.Formats.duree;

import java.util.ArrayList;
import java.util.List;

import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.ProfilConsommation.EtatPiece;
import ma.projet.maisonconnectee.ia.ProfilConsommation.UsageAppareil;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandation.Categorie;
import ma.projet.maisonconnectee.ia.Recommandation.Geste;

/**
 * Conseil « fermez les volets » quand la clim ou le chauffage fonctionne (T8.2).
 *
 * <ul>
 *   <li>clim allumée entre 11 h et 18 h dans une pièce aux volets ouverts : le soleil réchauffe
 *       la pièce et la clim compense ;</li>
 *   <li>chauffage allumé le soir ou la nuit (19 h – 7 h) dans une pièce aux volets ouverts :
 *       la chaleur s'échappe par les fenêtres.</li>
 * </ul>
 * C'est un conseil de l'instant : il propose de fermer les volets tout de suite. On n'estime pas
 * l'économie (elle dépend du soleil et de l'isolation), plutôt que d'afficher un chiffre inventé.
 */
final class ConseilVolets implements Heuristique {

    @Override
    public List<Recommandation> appliquer(ProfilConsommation profil) {
        int heure = profil.fin().getHour();
        List<Recommandation> conseils = new ArrayList<>();
        for (UsageAppareil appareil : profil.appareils()) {
            if (!appareil.allume()) {
                continue;
            }
            boolean climEnJournee = appareil.type() == TypeAppareil.CLIMATISEUR && heure >= 11 && heure < 18;
            boolean chauffageLaNuit = appareil.type() == TypeAppareil.CHAUFFAGE && (heure >= 19 || heure < 7);
            EtatPiece piece = profil.piece(appareil.piece()).orElse(null);
            if ((!climEnJournee && !chauffageLaNuit) || piece == null || !piece.voletOuvert()) {
                continue;
            }
            List<String> volets = profil.appareils().stream()
                    .filter(a -> a.type() == TypeAppareil.VOLET && a.piece().equals(piece.nom()))
                    .map(UsageAppareil::nom).toList();
            String raison = climEnJournee
                    ? "le soleil entre par les volets ouverts : les fermer aux heures chaudes limite la chaleur que la clim doit évacuer."
                    : "la nuit, des volets fermés gardent la chaleur dans la pièce.";
            String detail = "« " + appareil.nom() + " » fonctionne depuis " + duree(appareil.enMarcheDepuis()) + " et " + raison;
            conseils.add(new Recommandation(Categorie.CHAUFFAGE_CLIM,
                    "Fermez les volets de la pièce « " + piece.nom() + " »", detail, 0, 0,
                    volets.isEmpty() ? Geste.AUCUN : new Geste.Agir(Operation.FERMER, volets)));
        }
        return conseils;
    }
}
