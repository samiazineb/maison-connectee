package ma.projet.maisonconnectee.ia.conseil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.ia.ProfilConsommation;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.ia.Recommandeur;

/**
 * Le recommandeur local : il applique des règles de bon sens à la consommation (T8.2).
 *
 * <p>Chaque règle est une {@link Heuristique} indépendante ; ce recommandeur les applique toutes,
 * rassemble leurs conseils et les classe :
 * <ol>
 *   <li>d'abord les conseils à appliquer <b>tout de suite</b> (éteindre un appareil, fermer des
 *       volets) ;</li>
 *   <li>puis les autres, de la plus grosse économie à la plus petite.</li>
 * </ol>
 * Une heuristique qui plante n'empêche pas les autres de répondre.
 */
public class RecommandeurHeuristique implements Recommandeur {

    private static final Logger log = LoggerFactory.getLogger(RecommandeurHeuristique.class);

    private final List<Heuristique> heuristiques;

    /**
     * Crée le recommandeur avec les six règles de l'application : pièce vide, volets, appareil
     * gourmand, éclairage en plein jour, chauffage et clim ensemble, tarif.
     */
    public RecommandeurHeuristique() {
        this(List.of(new ConseilPieceVide(), new ConseilVolets(), new ConseilGrosConsommateur(),
                new ConseilEclairage(), new ConseilChauffageEtClim(), new ConseilTarif()));
    }

    /**
     * Crée un recommandeur avec ses propres règles.
     *
     * @param heuristiques les règles à appliquer
     */
    public RecommandeurHeuristique(List<Heuristique> heuristiques) {
        this.heuristiques = List.copyOf(heuristiques);
    }

    @Override
    public String getNom() {
        return "Règles de bon sens";
    }

    @Override
    public String decrire() {
        return heuristiques.size() + " règles d'expert appliquées à votre consommation : appareil gourmand, "
                + "tarif, éclairage, chauffage et clim, volets, pièces vides.";
    }

    @Override
    public List<Recommandation> recommander(ProfilConsommation profil) {
        List<Recommandation> conseils = new ArrayList<>();
        for (Heuristique heuristique : heuristiques) {
            try {
                conseils.addAll(heuristique.appliquer(profil));
            } catch (RuntimeException e) {
                log.warn("Une heuristique de conseil a échoué : {}", e.toString());
            }
        }
        conseils.sort(Comparator.comparingInt((Recommandation r) -> r.geste() instanceof Recommandation.Geste.Agir ? 0 : 1)
                .thenComparing(Comparator.comparingDouble(Recommandation::economieMadMois).reversed()));
        return List.copyOf(conseils);
    }

    @Override
    public String toString() {
        return getNom();
    }
}
