package ma.projet.maisonconnectee.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.AppareilFactory;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.ActionZone;
import ma.projet.maisonconnectee.domain.action.ReglerConsigneAction;
import ma.projet.maisonconnectee.domain.action.ReglerNiveauAction;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.regle.MoteurRegles;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.condition.Condition;
import ma.projet.maisonconnectee.regle.condition.ConditionComposee;
import ma.projet.maisonconnectee.regle.condition.ConditionDepuis;
import ma.projet.maisonconnectee.regle.condition.ConditionDetection;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionNon;
import ma.projet.maisonconnectee.regle.condition.ConditionSeuil;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.Scenario;
import ma.projet.maisonconnectee.securite.AccesRefuseException;
import ma.projet.maisonconnectee.securite.Permission;
import ma.projet.maisonconnectee.securite.Utilisateur;

/**
 * Couche service de l'écran « Administration » : CRUD des <b>pièces</b> et des <b>appareils</b>.
 *
 * <p>L'écran n'appelle jamais directement le modèle : il passe par ce service, qui
 * <ol>
 *   <li>vérifie que le compte connecté a la permission {@link Permission#ADMINISTRER}
 *       (contrôle d'accès côté service, pas seulement des boutons cachés) ;</li>
 *   <li>applique les règles de gestion ;</li>
 *   <li>modifie la maison, que la sauvegarde enregistre ensuite dans la base.</li>
 * </ol>
 *
 * <p><b>Règles de gestion :</b> deux pièces (ou deux appareils de la maison) ne portent pas le
 * même nom ; on ne supprime pas une pièce qui contient encore des appareils, ni une pièce visée
 * par un scénario ou une règle ; on ne supprime pas un appareil utilisé par un scénario ou par
 * une règle (il faut d'abord les modifier) ; supprimer un appareil efface son historique de
 * consommation.
 */
public class ServiceAdministration {

    private static final Logger log = LoggerFactory.getLogger(ServiceAdministration.class);

    private final Maison maison;
    private final GestionnaireScenarios scenarios;
    private final MoteurRegles regles;
    private final HistoriqueConsommation historique;
    private final Supplier<Utilisateur> session;
    private final AppareilFactory fabrique = new AppareilFactory();

    /**
     * Crée le service.
     *
     * @param maison     la maison à administrer
     * @param scenarios  les scénarios (pour savoir si un appareil est utilisé)
     * @param regles     les règles (pour savoir si un appareil est utilisé)
     * @param historique l'historique de consommation (effacé pour un appareil supprimé)
     * @param session    donne le compte connecté ({@code null} si personne)
     */
    public ServiceAdministration(Maison maison, GestionnaireScenarios scenarios, MoteurRegles regles,
                                 HistoriqueConsommation historique, Supplier<Utilisateur> session) {
        this.maison = Objects.requireNonNull(maison);
        this.scenarios = Objects.requireNonNull(scenarios);
        this.regles = Objects.requireNonNull(regles);
        this.historique = Objects.requireNonNull(historique);
        this.session = Objects.requireNonNull(session);
    }

    // ----- Pièces -----

    /**
     * Crée une pièce vide.
     *
     * @param nom le nom de la pièce
     * @return la pièce créée
     * @throws AccesRefuseException     si le compte connecté n'est pas administrateur
     * @throws IllegalArgumentException si le nom est vide ou déjà pris
     */
    public Piece creerPiece(String nom) {
        verifierAdmin();
        String propre = nomValide(nom);
        Piece piece = maison.ajouterPiece(new Piece(propre));
        log.info("Pièce « {} » créée", propre);
        return piece;
    }

    /**
     * Renomme une pièce.
     *
     * @param piece la pièce
     * @param nom   son nouveau nom
     * @throws AccesRefuseException     si le compte connecté n'est pas administrateur
     * @throws IllegalArgumentException si le nom est vide ou déjà pris par une autre pièce
     */
    public void renommerPiece(Piece piece, String nom) {
        verifierAdmin();
        String propre = nomValide(nom);
        maison.trouverPiece(propre).filter(p -> p != piece).ifPresent(p -> {
            throw new IllegalArgumentException(Messages.t("admin.pieceNomPris", propre));
        });
        String ancien = piece.getNom();
        piece.setNom(propre);
        log.info("Pièce « {} » renommée en « {} »", ancien, propre);
    }

    /**
     * Supprime une pièce vide.
     *
     * @param piece la pièce
     * @throws AccesRefuseException     si le compte connecté n'a pas le droit de supprimer
     * @throws IllegalArgumentException si la pièce contient des appareils ou est visée par un
     *                                  scénario ou une règle
     */
    public void supprimerPiece(Piece piece) {
        verifierAdmin();
        if (!piece.getAppareils().isEmpty()) {
            throw new IllegalArgumentException(Messages.t("admin.pieceNonVide", piece.getNom(),
                    piece.getAppareils().size()));
        }
        List<String> utilisateurs = utilisateursDe(piece);
        if (!utilisateurs.isEmpty()) {
            throw new IllegalArgumentException(Messages.t("admin.pieceUtilisee", piece.getNom(),
                    String.join(", ", utilisateurs)));
        }
        maison.retirerPiece(piece);
        log.info("Pièce « {} » supprimée", piece.getNom());
    }

    // ----- Appareils -----

    /**
     * Crée un appareil et l'installe dans une pièce.
     *
     * @param piece la pièce
     * @param type  le type d'appareil
     * @param nom   son nom, unique dans la maison
     * @return l'appareil créé
     * @throws AccesRefuseException     si le compte connecté n'est pas administrateur
     * @throws IllegalArgumentException si une donnée manque ou si le nom est déjà pris
     */
    public Appareil creerAppareil(Piece piece, TypeAppareil type, String nom) {
        verifierAdmin();
        if (piece == null) {
            throw new IllegalArgumentException(Messages.t("admin.pieceObligatoire"));
        }
        if (type == null) {
            throw new IllegalArgumentException(Messages.t("admin.typeObligatoire"));
        }
        String propre = nomAppareilLibre(nom, null);
        Appareil appareil = fabrique.creerDans(piece, type, propre);
        log.info("Appareil « {} » ({}) créé dans « {} »", propre, type, piece.getNom());
        return appareil;
    }

    /**
     * Modifie un appareil : son nom et sa pièce.
     *
     * @param appareil l'appareil
     * @param nom      son nouveau nom, unique dans la maison
     * @param piece    sa nouvelle pièce
     * @throws AccesRefuseException     si le compte connecté n'est pas administrateur
     * @throws IllegalArgumentException si une donnée manque ou si le nom est déjà pris
     */
    public void modifierAppareil(Appareil appareil, String nom, Piece piece) {
        verifierAdmin();
        if (piece == null) {
            throw new IllegalArgumentException(Messages.t("admin.pieceObligatoire"));
        }
        String propre = nomAppareilLibre(nom, appareil);
        appareil.setNom(propre);
        piece.ajouter(appareil);
        log.info("Appareil n° {} modifié : « {} » dans « {} »", appareil.getId(), propre, piece.getNom());
    }

    /**
     * Supprime un appareil et son historique de consommation.
     *
     * @param appareil l'appareil
     * @throws AccesRefuseException     si le compte connecté n'est pas administrateur
     * @throws IllegalArgumentException si un scénario ou une règle l'utilise encore
     */
    public void supprimerAppareil(Appareil appareil) {
        verifierAdmin();
        List<String> utilisateurs = utilisateursDe(appareil);
        if (!utilisateurs.isEmpty()) {
            throw new IllegalArgumentException(Messages.t("admin.appareilUtilise", appareil.getNom(),
                    String.join(", ", utilisateurs)));
        }
        appareil.getPiece().ifPresent(p -> p.retirer(appareil));
        historique.oublier(appareil);
        log.info("Appareil « {} » supprimé", appareil.getNom());
    }

    /**
     * Retourne les scénarios et les règles qui utilisent un appareil ou une pièce.
     *
     * @param element un appareil ou une pièce
     * @return par exemple {@code ["scénario « Bonne nuit »", "règle « Lumière couloir »"]}
     */
    public List<String> utilisateursDe(ElementMaison element) {
        List<String> trouves = new ArrayList<>();
        for (Scenario scenario : scenarios.getScenarios()) {
            if (scenario.getActions().stream().anyMatch(a -> elementsDe(a).contains(element))) {
                trouves.add(Messages.t("admin.parScenario", scenario.getNom()));
            }
        }
        for (Regle regle : regles.getRegles()) {
            Set<ElementMaison> elements = new LinkedHashSet<>(elementsDe(regle.getAction()));
            elements.addAll(appareilsDe(regle.getCondition()));
            if (elements.contains(element)) {
                trouves.add(Messages.t("admin.parRegle", regle.getNom()));
            }
        }
        return trouves;
    }

    // ----- Règles de gestion et outils -----

    // Ce qu'une action désigne directement : un appareil, ou la pièce d'une action de zone.
    // (Un scénario lancé par un autre est vérifié pour lui-même : on ne descend pas dedans.)
    private static Set<ElementMaison> elementsDe(Action action) {
        return switch (action) {
            case ActionAppareil a -> Set.of(a.getAppareil());
            case ReglerNiveauAction<?> a -> Set.of(a.getAppareil());
            case ReglerConsigneAction<?> a -> Set.of(a.getAppareil());
            case ActionZone a -> Set.of(a.getZone());
            default -> Set.of();
        };
    }

    // Les appareils lus par une condition (capteurs, état d'un appareil), en parcourant l'arbre.
    private static Set<ElementMaison> appareilsDe(Condition condition) {
        Set<ElementMaison> trouves = new LinkedHashSet<>();
        switch (condition) {
            case ConditionSeuil c -> trouves.add(c.getCapteur());
            case ConditionDetection c -> trouves.add(c.getCapteur());
            case ConditionEtatAppareil c -> trouves.add(c.getAppareil());
            case ConditionNon c -> trouves.addAll(appareilsDe(c.getCondition()));
            case ConditionDepuis c -> trouves.addAll(appareilsDe(c.getCondition()));
            case ConditionComposee c -> c.getConditions().forEach(sous -> trouves.addAll(appareilsDe(sous)));
            default -> {
                // Condition horaire : aucun appareil.
            }
        }
        return trouves;
    }

    private String nomAppareilLibre(String nom, Appareil saufLui) {
        String propre = nomValide(nom);
        boolean pris = maison.getAppareils().stream()
                .anyMatch(a -> a != saufLui && a.getNom().equalsIgnoreCase(propre));
        if (pris) {
            throw new IllegalArgumentException(Messages.t("admin.appareilNomPris", propre));
        }
        return propre;
    }

    private static String nomValide(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException(Messages.t("admin.nomObligatoire"));
        }
        if (nom.strip().length() > 100) {
            throw new IllegalArgumentException(Messages.t("admin.nomTropLong"));
        }
        return nom.strip();
    }

    private void verifierAdmin() {
        Utilisateur utilisateur = session.get();
        if (utilisateur == null) {
            throw new AccesRefuseException(null, Permission.ADMINISTRER);
        }
        utilisateur.verifier(Permission.ADMINISTRER);
    }
}
