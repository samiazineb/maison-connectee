package ma.projet.maisonconnectee.ia;

import java.util.List;

/**
 * Un modèle qui propose des conseils pour économiser l'énergie (T8.1, T8.2).
 *
 * <p>Pattern <b>Strategy</b> : l'écran des analyses affiche les conseils sans savoir comment ils
 * ont été trouvés (règles de bon sens, modèle appris, service distant...).
 *
 * <p>Le recommandeur ne lit pas la maison directement : il reçoit un {@link ProfilConsommation},
 * une « photographie » de la maison faite uniquement de données (qui consomme quoi, quand, à quel
 * prix). C'est ce qui permet de le remplacer par un service distant : il suffit d'envoyer ce
 * profil et de relire les conseils.
 */
public interface Recommandeur extends ModeleIA {

    /**
     * Propose des conseils adaptés à un profil de consommation.
     *
     * @param profil la photographie de la consommation de la maison
     * @return les conseils, du plus utile au moins utile ; une liste vide si aucun ne s'applique
     * @throws AnalyseImpossibleException si un modèle distant ne répond pas
     */
    List<Recommandation> recommander(ProfilConsommation profil);
}
