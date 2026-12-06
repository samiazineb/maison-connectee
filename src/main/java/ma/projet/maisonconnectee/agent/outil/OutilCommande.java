package ma.projet.maisonconnectee.agent.outil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.ArgumentInvalideException;
import ma.projet.maisonconnectee.agent.Famille;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResolveurCibles;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.agent.Texte;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.capteur.Capteur;
import ma.projet.maisonconnectee.ia.habitude.JournalActivite;

/**
 * Applique une {@link Operation} (allumer, éteindre, ouvrir, fermer, verrouiller,
 * déverrouiller) à un appareil, une famille d'appareils ou une pièce (T9.1).
 *
 * <p>Une seule classe sert aux six outils : chaque instance reçoit son opération (c'est
 * l'opération, une enum avec un comportement par constante, qui sait agir). L'action est faite
 * par une {@link ActionAppareil}, la même commande que pour les scénarios (pattern Command,
 * phase 5).
 */
public class OutilCommande implements OutilAgent {

    /** Valeur spéciale du paramètre « famille » : tous les appareils concernés. */
    public static final String TOUT = "tout";

    private final Operation operation;
    private final ResolveurCibles resolveur;

    /**
     * Crée l'outil.
     *
     * @param operation l'opération à faire
     * @param resolveur pour retrouver les appareils visés
     */
    public OutilCommande(Operation operation, ResolveurCibles resolveur) {
        this.operation = operation;
        this.resolveur = resolveur;
    }

    @Override
    public String getId() {
        return Texte.normaliser(operation.getVerbe());
    }

    @Override
    public String getDescription() {
        String exemple = switch (operation) {
            case ALLUMER -> "Exemples : les lumières du salon, la lampe de chevet, la climatisation.";
            case ETEINDRE -> "Exemples : les lumières d'une pièce, le chauffage, tout dans la maison (« tout » épargne "
                    + "le réfrigérateur, le thermostat et la sécurité).";
            case OUVRIR, FERMER -> "Concerne les volets roulants (par défaut tous ceux de la zone).";
            case VERROUILLER, DEVERROUILLER -> "Concerne la serrure de la porte d'entrée.";
        };
        return operation.getVerbe() + " un appareil précis, une famille d'appareils ou toute une pièce. "
                + exemple + " Sans pièce ni appareil, la commande vise toute la maison.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        List<String> familles = new ArrayList<>(Famille.identifiants());
        familles.add(TOUT);
        return List.of(
                ParametreOutil.texte("piece", "Nom de la pièce (par exemple « Salon »). Absent = toute la maison.", false),
                ParametreOutil.texte("appareil", "Nom exact d'un appareil précis, si la demande en vise un.", false),
                ParametreOutil.choix("famille", "Famille d'appareils visée. Par défaut : "
                        + parDefaut().map(Famille::getId).orElse("tout") + ".", false, familles));
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        Optional<String> nomFamille = arguments.texte("famille");
        boolean tout = nomFamille.map(f -> Texte.normaliser(f).equals(TOUT)).orElse(false);
        Optional<Famille> famille = tout ? Optional.empty() : nomFamille.map(f -> Famille.parId(f)
                .orElseThrow(() -> new ArgumentInvalideException("Famille inconnue : « " + f + " »")));

        Predicate<Appareil> compatible = a -> !(a instanceof Capteur<?>) && operation.sAppliqueA(a);
        if (tout) {
            // « Tout éteindre » ne coupe ni le réfrigérateur (prises), ni la sécurité, ni le thermostat.
            compatible = compatible.and(a -> !Famille.PRISE.contient(a) || arguments.texte("appareil").isPresent())
                    .and(a -> !Famille.ALARME.contient(a) && !Famille.CAMERA.contient(a) && !Famille.SERRURE.contient(a)
                            && !Famille.THERMOSTAT.contient(a));
        }
        List<Appareil> cibles = resolveur.cibles(arguments.texte("piece"), arguments.texte("appareil"), famille,
                tout ? null : parDefaut().orElse(null), compatible, operation.getVerbe().toLowerCase());

        List<Appareil> faits = new ArrayList<>();
        List<Appareil> dejaFaits = new ArrayList<>();
        for (Appareil appareil : cibles) {
            if (JournalActivite.etatDe(appareil).filter(etat -> etat == operation).isPresent()) {
                dejaFaits.add(appareil);
            } else {
                new ActionAppareil(appareil, operation).executer();
                faits.add(appareil);
            }
        }
        StringBuilder message = new StringBuilder();
        if (!faits.isEmpty()) {
            message.append(participe(faits.size())).append(" : ").append(ResolveurCibles.nomsAppareils(faits)).append('.');
        }
        if (!dejaFaits.isEmpty()) {
            message.append(message.isEmpty() ? "" : " ")
                    .append("Déjà ").append(participe(dejaFaits.size()).toLowerCase())
                    .append(" : ").append(ResolveurCibles.nomsAppareils(dejaFaits)).append('.');
        }
        return faits.isEmpty() ? ResultatOutil.information(message.toString()) : ResultatOutil.action(message.toString());
    }

    /**
     * Retourne l'opération faite par cet outil.
     *
     * @return l'opération
     */
    public Operation getOperation() {
        return operation;
    }

    // La famille visée quand la demande n'en cite aucune (« allume le salon » = les lumières).
    private Optional<Famille> parDefaut() {
        return switch (operation) {
            case ALLUMER, ETEINDRE -> Optional.of(Famille.LUMIERE);
            case OUVRIR, FERMER -> Optional.of(Famille.VOLET);
            case VERROUILLER, DEVERROUILLER -> Optional.of(Famille.SERRURE);
        };
    }

    private String participe(int nombre) {
        String singulier = switch (operation) {
            case ALLUMER -> "Allumé";
            case ETEINDRE -> "Éteint";
            case OUVRIR -> "Ouvert";
            case FERMER -> "Fermé";
            case VERROUILLER -> "Verrouillé";
            case DEVERROUILLER -> "Déverrouillé";
        };
        return nombre > 1 && !singulier.endsWith("s") ? singulier + "s" : singulier;
    }
}
