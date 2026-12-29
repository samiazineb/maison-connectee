package ma.projet.maisonconnectee.persistance;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.consommation.Enregistrement;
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
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capacite.Reglable;
import ma.projet.maisonconnectee.domain.capacite.Variable;
import ma.projet.maisonconnectee.domain.capteur.CapteurBinaire;
import ma.projet.maisonconnectee.domain.capteur.CapteurNumerique;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.AppareilSauve;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.CreneauSauve;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.PieceSauvee;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.Preferences;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.RegleSauvee;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.ScenarioSauve;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.condition.Condition;
import ma.projet.maisonconnectee.regle.condition.ConditionDepuis;
import ma.projet.maisonconnectee.regle.condition.ConditionDetection;
import ma.projet.maisonconnectee.regle.condition.ConditionEt;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionHeure;
import ma.projet.maisonconnectee.regle.condition.ConditionNon;
import ma.projet.maisonconnectee.regle.condition.ConditionOu;
import ma.projet.maisonconnectee.regle.condition.ConditionSeuil;
import ma.projet.maisonconnectee.scenario.Programmation;
import ma.projet.maisonconnectee.scenario.Scenario;

/**
 * Passe des objets du domaine aux objets de sauvegarde, et inversement (T11.1).
 *
 * <p>C'est un <b>convertisseur</b> (« mapper ») : le domaine ne sait rien du fichier JSON, et
 * le fichier ne contient rien d'autre que des données simples. Les deux sens :
 * <ul>
 *   <li>{@link #capturer} photographie l'état courant ;</li>
 *   <li>{@link #restaurer} reconstruit des objets neufs, avec la fabrique d'appareils (T1.6).</li>
 * </ul>
 *
 * <p>Le rechargement est <b>tolérant</b> : un élément abîmé (règle qui vise un appareil disparu,
 * consigne hors limites…) est ignoré avec un avertissement, au lieu d'empêcher toute
 * l'application de démarrer.
 */
public final class ConvertisseurEtat {

    private static final Logger log = LoggerFactory.getLogger(ConvertisseurEtat.class);

    private ConvertisseurEtat() {
        // Classe utilitaire.
    }

    /**
     * Ce que l'on obtient en relisant une sauvegarde : des objets du domaine prêts à l'emploi.
     *
     * @param maison            la maison, ses pièces et ses appareils (avec leur état)
     * @param scenarios         les scénarios
     * @param regles            les règles, avec leurs statistiques
     * @param instant           l'heure simulée à reprendre
     * @param origineHistorique le début de l'historique de consommation
     * @param historique        l'historique, créneau par créneau
     * @param preferences       les préférences de l'utilisateur (jamais {@code null})
     * @param avertissements    les éléments ignorés car abîmés
     */
    public record Restauration(Maison maison, List<Scenario> scenarios, List<Regle> regles, LocalDateTime instant,
                               LocalDateTime origineHistorique, List<Enregistrement> historique,
                               Preferences preferences, List<String> avertissements) {
    }

    // =====================================================================
    //  Domaine -> sauvegarde
    // =====================================================================

    /**
     * Photographie l'état de l'application.
     *
     * @param maison      la maison
     * @param scenarios   les scénarios
     * @param regles      les règles
     * @param historique  l'historique de consommation
     * @param instant     l'heure simulée actuelle
     * @param preferences les préférences de l'utilisateur
     * @return l'état, prêt à être écrit
     */
    public static EtatSauvegarde capturer(Maison maison, List<Scenario> scenarios, List<Regle> regles,
                                          HistoriqueConsommation historique, LocalDateTime instant,
                                          Preferences preferences) {
        Objects.requireNonNull(maison, "La maison est obligatoire");
        List<PieceSauvee> pieces = new ArrayList<>();
        for (Piece piece : maison.getPieces()) {
            pieces.add(new PieceSauvee(piece.getNom(), piece.getAppareils().stream()
                    .map(ConvertisseurEtat::appareil).toList()));
        }
        List<ScenarioSauve> scenariosSauves = new ArrayList<>();
        for (Scenario scenario : scenarios) {
            List<ActionSauvee> actions = new ArrayList<>();
            for (Action action : scenario.getActions()) {
                try {
                    actions.add(action(action));
                } catch (IllegalArgumentException e) {
                    log.warn("Scénario « {} » : {}", scenario.getNom(), e.getMessage());
                }
            }
            Programmation prog = scenario.getProgrammation().orElse(null);
            scenariosSauves.add(new ScenarioSauve(scenario.getNom(), actions,
                    prog == null ? null : prog.heure().toString(), prog == null ? null : prog.active()));
        }
        List<RegleSauvee> reglesSauvees = new ArrayList<>();
        for (Regle regle : regles) {
            try {
                reglesSauvees.add(new RegleSauvee(regle.getNom(), condition(regle.getCondition()),
                        action(regle.getAction()), regle.getPriorite(), regle.getAntiRebond().toSeconds(),
                        regle.isActive(), regle.getNombreDeclenchements(),
                        regle.getDernierDeclenchement().map(LocalDateTime::toString).orElse(null)));
            } catch (IllegalArgumentException e) {
                log.warn("Règle « {} » non sauvegardée : {}", regle.getNom(), e.getMessage());
            }
        }
        // L'historique : un créneau = la table « numéro d'appareil → kWh ».
        Map<LocalDateTime, Map<Integer, Double>> parCreneau = new LinkedHashMap<>();
        // Seuls les appareils encore dans la maison : un appareil supprimé n'a plus de relevés.
        Set<Integer> presents = new HashSet<>();
        maison.getAppareils().forEach(a -> presents.add(a.getId()));
        for (Enregistrement e : historique.tousLesEnregistrements()) {
            if (!presents.contains(e.appareil().getId())) {
                continue;
            }
            parCreneau.computeIfAbsent(e.creneau(), c -> new HashMap<>()).put(e.appareil().getId(), e.energieKwh());
        }
        List<CreneauSauve> creneaux = new ArrayList<>();
        parCreneau.forEach((debut, energies) -> creneaux.add(new CreneauSauve(debut.toString(), energies)));

        return new EtatSauvegarde(EtatSauvegarde.VERSION, LocalDateTime.now().withNano(0).toString(),
                instant.toString(), preferences, maison.getNom(), pieces, scenariosSauves, reglesSauvees,
                historique.getOrigine().toString(), creneaux);
    }

    private static AppareilSauve appareil(Appareil a) {
        boolean allume = a instanceof Allumable allumable && allumable.estAllume();
        Integer niveau = a instanceof Variable v ? v.getNiveau() : null;
        Double consigne = a instanceof Reglable r ? r.getValeurCible() : null;
        Boolean verrouillee = a instanceof Serrure s ? s.estVerrouillee() : null;
        Double mesure = a instanceof CapteurNumerique c ? c.getMesure() : null;
        Boolean detection = a instanceof CapteurBinaire c ? c.getMesure() : null;
        return new AppareilSauve(a.getId(), a.getType(), a.getNom(), allume, a.getEnergieConsommee(),
                niveau, consigne, verrouillee, mesure, detection);
    }

    /**
     * Traduit une action du domaine. {@code switch} sur le <b>type</b> de l'objet (Java 21).
     *
     * @param action l'action
     * @return sa version sauvegardable
     * @throws IllegalArgumentException si ce genre d'action ne peut pas être sauvegardé
     */
    static ActionSauvee action(Action action) {
        return switch (action) {
            case ActionAppareil a -> new ActionSauvee.SurAppareil(a.getAppareil().getId(), a.getOperation());
            case ActionZone z -> new ActionSauvee.SurZone(
                    z.getZone() instanceof Piece piece ? piece.getNom() : null, z.getOperation(),
                    z.getTypes().size() == TypeAppareil.values().length ? null : List.copyOf(z.getTypes()));
            case ReglerNiveauAction<?> n -> new ActionSauvee.Niveau(n.getAppareil().getId(), n.getNiveau());
            case ReglerConsigneAction<?> c -> new ActionSauvee.Consigne(c.getAppareil().getId(), c.getConsigne());
            case Scenario s -> new ActionSauvee.LancerScenario(s.getNom());
            default -> throw new IllegalArgumentException("action impossible à sauvegarder : " + action.decrire());
        };
    }

    /**
     * Traduit une condition du domaine (arbre de conditions : appel récursif).
     *
     * @param condition la condition
     * @return sa version sauvegardable
     * @throws IllegalArgumentException si ce genre de condition ne peut pas être sauvegardé
     */
    static ConditionSauvee condition(Condition condition) {
        return switch (condition) {
            case ConditionEt et -> new ConditionSauvee.Et(et.getConditions().stream()
                    .map(ConvertisseurEtat::condition).toList());
            case ConditionOu ou -> new ConditionSauvee.Ou(ou.getConditions().stream()
                    .map(ConvertisseurEtat::condition).toList());
            case ConditionNon non -> new ConditionSauvee.Non(condition(non.getCondition()));
            case ConditionDepuis d -> new ConditionSauvee.Depuis(condition(d.getCondition()), d.getDuree().toSeconds());
            case ConditionHeure h -> new ConditionSauvee.Heure(h.getDebut().toString(), h.getFin().toString());
            case ConditionSeuil s -> new ConditionSauvee.Seuil(s.getCapteur().getId(), s.getComparateur(), s.getSeuil());
            case ConditionDetection d -> new ConditionSauvee.Detection(d.getCapteur().getId(), d.isDetectionAttendue());
            case ConditionEtatAppareil e -> new ConditionSauvee.EtatDe(e.getAppareil().getId(), e.getEtatAttendu());
            default -> throw new IllegalArgumentException("condition impossible à sauvegarder : " + condition.decrire());
        };
    }

    // =====================================================================
    //  Sauvegarde -> domaine
    // =====================================================================

    /**
     * Reconstruit les objets du domaine à partir d'un état relu.
     *
     * @param etat l'état relu
     * @return la maison, les scénarios, les règles, l'historique et les préférences
     * @throws PersistanceException si l'état est inutilisable (aucune pièce lisible, heure invalide…)
     */
    public static Restauration restaurer(EtatSauvegarde etat) {
        Objects.requireNonNull(etat, "L'état est obligatoire");
        return new Reconstruction(etat).executer();
    }

    /** Une reconstruction : garde la table « numéro du fichier → appareil recréé ». */
    private static final class Reconstruction {

        private final EtatSauvegarde etat;
        private final AppareilFactory fabrique = new AppareilFactory();
        private final Map<Integer, Appareil> appareils = new HashMap<>();
        private final Map<String, Scenario> scenarios = new LinkedHashMap<>();
        private final List<String> avertissements = new ArrayList<>();
        private Maison maison;

        Reconstruction(EtatSauvegarde etat) {
            this.etat = etat;
        }

        Restauration executer() {
            LocalDateTime instant = instant(etat.instant(), "heure simulée");
            maison = new Maison(etat.nomMaison() == null || etat.nomMaison().isBlank() ? "Ma maison" : etat.nomMaison());
            for (PieceSauvee p : etat.pieces()) {
                try {
                    Piece piece = maison.ajouterPiece(new Piece(p.nom()));
                    p.appareils().forEach(a -> recreer(piece, a));
                } catch (RuntimeException e) {
                    avertir("pièce « " + p.nom() + " » ignorée : " + e.getMessage());
                }
            }
            if (maison.getPieces().isEmpty()) {
                throw new PersistanceException("La sauvegarde ne contient aucune pièce lisible");
            }
            // Deux passes : d'abord les scénarios vides, puis leurs actions. Un scénario peut
            // ainsi lancer un autre scénario déclaré plus loin dans le fichier.
            for (ScenarioSauve s : etat.scenarios()) {
                try {
                    Scenario scenario = new Scenario(s.nom());
                    if (s.heure() != null) {
                        scenario.setProgrammation(new Programmation(LocalTime.parse(s.heure()),
                                !Boolean.FALSE.equals(s.active())));
                    }
                    if (scenarios.putIfAbsent(scenario.getNom().toLowerCase(), scenario) != null) {
                        avertir("scénario « " + s.nom() + " » en double, ignoré");
                    }
                } catch (RuntimeException e) {
                    avertir("scénario « " + s.nom() + " » ignoré : " + e.getMessage());
                }
            }
            for (ScenarioSauve s : etat.scenarios()) {
                Scenario scenario = s.nom() == null ? null : scenarios.get(s.nom().strip().toLowerCase());
                if (scenario == null || !scenario.getActions().isEmpty()) {
                    continue;
                }
                for (ActionSauvee a : s.actions()) {
                    try {
                        scenario.ajouter(action(a));
                    } catch (RuntimeException e) {
                        avertir("scénario « " + s.nom() + " » : une action ignorée (" + e.getMessage() + ")");
                    }
                }
            }
            List<Regle> regles = new ArrayList<>();
            for (RegleSauvee r : etat.regles()) {
                try {
                    Regle regle = new Regle(r.nom(), condition(r.condition()), action(r.action()),
                            r.priorite() == null ? Priorite.NORMALE : r.priorite(),
                            Duration.ofSeconds(Math.max(0, r.antiRebondSecondes())));
                    regle.setActive(r.active());
                    regle.restaurerStatistiques(Math.max(0, r.declenchements()),
                            r.dernierDeclenchement() == null ? null : LocalDateTime.parse(r.dernierDeclenchement()));
                    regles.add(regle);
                } catch (RuntimeException e) {
                    avertir("règle « " + r.nom() + " » ignorée : " + e.getMessage());
                }
            }
            List<Enregistrement> historique = new ArrayList<>();
            for (CreneauSauve c : etat.historique()) {
                try {
                    LocalDateTime debut = LocalDateTime.parse(c.debut());
                    c.energies().forEach((ref, kwh) -> {
                        Appareil a = appareils.get(ref);
                        if (a != null && kwh != null && kwh > 0) {
                            historique.add(new Enregistrement(debut, a, kwh));
                        }
                    });
                } catch (RuntimeException e) {
                    avertir("créneau d'historique ignoré : " + e.getMessage());
                }
            }
            LocalDateTime origine = etat.origineHistorique() == null ? instant
                    : instant(etat.origineHistorique(), "origine de l'historique");
            Preferences preferences = etat.preferences() != null ? etat.preferences()
                    : new Preferences(null, null, null, 0, null);
            return new Restauration(maison, List.copyOf(scenarios.values()), regles, instant, origine,
                    historique, preferences, List.copyOf(avertissements));
        }

        // Recrée un appareil avec la fabrique (T1.6), puis lui rend son état.
        private void recreer(Piece piece, AppareilSauve s) {
            try {
                Objects.requireNonNull(s.type(), "type inconnu");
                Appareil a = fabrique.creerDans(piece, s.type(), s.nom());
                if (a instanceof Allumable allumable && !s.type().estCapteur()) {
                    if (s.allume()) {
                        allumable.allumer();
                    } else {
                        allumable.eteindre();
                    }
                }
                if (s.energieKwh() > 0) {
                    a.ajouterEnergie(s.energieKwh());
                }
                if (s.niveau() != null && a instanceof Variable v) {
                    v.setNiveau(Math.max(Variable.NIVEAU_MIN, Math.min(Variable.NIVEAU_MAX, s.niveau())));
                }
                if (s.consigne() != null && a instanceof Reglable r) {
                    r.setValeurCible(Math.max(r.getValeurMin(), Math.min(r.getValeurMax(), s.consigne())));
                }
                if (s.verrouillee() != null && a instanceof Serrure serrure) {
                    if (s.verrouillee()) {
                        serrure.verrouiller();
                    } else {
                        serrure.deverrouiller();
                    }
                }
                if (s.mesure() != null && a instanceof CapteurNumerique c && !s.mesure().isNaN()) {
                    c.setMesure(Math.max(c.getValeurMin(), Math.min(c.getValeurMax(), s.mesure())));
                }
                if (s.detection() != null && a instanceof CapteurBinaire c) {
                    c.setMesure(s.detection());
                }
                if (appareils.putIfAbsent(s.ref(), a) != null) {
                    avertir("numéro d'appareil " + s.ref() + " en double (« " + s.nom() + " »)");
                }
            } catch (RuntimeException e) {
                avertir("appareil « " + s.nom() + " » ignoré : " + e.getMessage());
            }
        }

        // switch sur une interface scellée : pas de « default », le compilateur vérifie
        // que les cinq sortes d'actions sont traitées.
        private Action action(ActionSauvee a) {
            Objects.requireNonNull(a, "action absente");
            return switch (a) {
                case ActionSauvee.SurAppareil s -> new ActionAppareil(appareil(s.appareil(), Appareil.class),
                        Objects.requireNonNull(s.operation(), "opération absente"));
                case ActionSauvee.SurZone z -> {
                    ElementMaison zone = z.piece() == null ? maison : maison.trouverPiece(z.piece())
                            .orElseThrow(() -> new IllegalArgumentException("pièce « " + z.piece() + " » introuvable"));
                    TypeAppareil[] types = z.types() == null || z.types().isEmpty() ? new TypeAppareil[0]
                            : EnumSet.copyOf(z.types()).toArray(new TypeAppareil[0]);
                    yield new ActionZone(zone, Objects.requireNonNull(z.operation(), "opération absente"), types);
                }
                case ActionSauvee.Niveau n -> niveau((Appareil & Variable) appareil(n.appareil(), Variable.class), n.niveau());
                case ActionSauvee.Consigne c ->
                        consigne((Appareil & Reglable) appareil(c.appareil(), Reglable.class), c.consigne());
                case ActionSauvee.LancerScenario l -> {
                    Scenario s = l.scenario() == null ? null : scenarios.get(l.scenario().strip().toLowerCase());
                    if (s == null) {
                        throw new IllegalArgumentException("scénario « " + l.scenario() + " » introuvable");
                    }
                    yield s;
                }
            };
        }

        private Condition condition(ConditionSauvee c) {
            Objects.requireNonNull(c, "condition absente");
            return switch (c) {
                case ConditionSauvee.Et et -> new ConditionEt(et.conditions().stream().map(this::condition).toList());
                case ConditionSauvee.Ou ou -> new ConditionOu(ou.conditions().stream().map(this::condition).toList());
                case ConditionSauvee.Non non -> new ConditionNon(condition(non.condition()));
                case ConditionSauvee.Depuis d -> new ConditionDepuis(condition(d.condition()), Duration.ofSeconds(d.secondes()));
                case ConditionSauvee.Heure h -> new ConditionHeure(LocalTime.parse(h.debut()), LocalTime.parse(h.fin()));
                case ConditionSauvee.Seuil s -> new ConditionSeuil(appareil(s.capteur(), CapteurNumerique.class),
                        Objects.requireNonNull(s.comparateur(), "comparateur absent"), s.seuil());
                case ConditionSauvee.Detection d -> new ConditionDetection(appareil(d.capteur(), CapteurBinaire.class),
                        d.attendue());
                case ConditionSauvee.EtatDe e -> new ConditionEtatAppareil(appareil(e.appareil(), Appareil.class),
                        Objects.requireNonNull(e.etat(), "état absent"));
            };
        }

        // Retrouve un appareil recréé par son numéro, en vérifiant qu'il a le bon type.
        private <T> T appareil(int ref, Class<T> type) {
            Appareil a = appareils.get(ref);
            if (a == null) {
                throw new IllegalArgumentException("appareil n° " + ref + " introuvable");
            }
            if (!type.isInstance(a)) {
                throw new IllegalArgumentException("« " + a.getNom() + " » n'est pas du bon type");
            }
            return type.cast(a);
        }

        private void avertir(String message) {
            log.warn("Sauvegarde : {}", message);
            avertissements.add(message);
        }

        private static LocalDateTime instant(String texte, String quoi) {
            try {
                return LocalDateTime.parse(Objects.requireNonNull(texte, quoi + " absente"));
            } catch (RuntimeException e) {
                throw new PersistanceException("Sauvegarde invalide : " + quoi + " illisible (" + texte + ")", e);
            }
        }
    }

    // Méthodes génériques : elles « capturent » le type intersection Appareil & Variable.
    private static <A extends Appareil & Variable> Action niveau(A appareil, int niveau) {
        return new ReglerNiveauAction<>(appareil, niveau);
    }

    private static <A extends Appareil & Reglable> Action consigne(A appareil, double consigne) {
        return new ReglerConsigneAction<>(appareil, consigne);
    }
}
