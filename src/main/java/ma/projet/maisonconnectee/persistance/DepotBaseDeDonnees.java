package ma.projet.maisonconnectee.persistance;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import ma.projet.maisonconnectee.persistance.EtatSauvegarde.AppareilSauve;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.CreneauSauve;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.PieceSauvee;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.Preferences;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.RegleSauvee;
import ma.projet.maisonconnectee.persistance.EtatSauvegarde.ScenarioSauve;
import ma.projet.maisonconnectee.persistance.bd.AppareilDao;
import ma.projet.maisonconnectee.persistance.bd.AppareilEntite;
import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.persistance.bd.CommandeDao;
import ma.projet.maisonconnectee.persistance.bd.CommandeEntite;
import ma.projet.maisonconnectee.persistance.bd.ConditionDao;
import ma.projet.maisonconnectee.persistance.bd.ConditionEntite;
import ma.projet.maisonconnectee.persistance.bd.MaisonDao;
import ma.projet.maisonconnectee.persistance.bd.MaisonEntite;
import ma.projet.maisonconnectee.persistance.bd.PieceDao;
import ma.projet.maisonconnectee.persistance.bd.PieceEntite;
import ma.projet.maisonconnectee.persistance.bd.RegleDao;
import ma.projet.maisonconnectee.persistance.bd.RegleEntite;
import ma.projet.maisonconnectee.persistance.bd.ReleveDao;
import ma.projet.maisonconnectee.persistance.bd.ReleveEntite;
import ma.projet.maisonconnectee.persistance.bd.ScenarioDao;
import ma.projet.maisonconnectee.persistance.bd.ScenarioEntite;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dépôt qui enregistre l'état de la maison dans une base de données (MySQL ou H2), par JDBC.
 *
 * <p>Il implémente la même interface {@link DepotEtat} que {@link DepotJson} : le reste de
 * l'application ne voit pas la différence (patron <em>Dépôt</em>). Il traduit l'état
 * ({@link EtatSauvegarde}) en lignes de tables, à l'aide d'un DAO par table.
 *
 * <p>Chaque sauvegarde est une <b>transaction</b> : on vide les tables puis on écrit le
 * nouvel état. Si quoi que ce soit échoue, la base revient exactement à l'état d'avant
 * (rollback) : on ne peut pas se retrouver avec une maison à moitié enregistrée.
 */
public class DepotBaseDeDonnees implements DepotEtat {

    private static final Logger log = LoggerFactory.getLogger(DepotBaseDeDonnees.class);

    private final BaseDeDonnees base;

    /**
     * Crée le dépôt. Les tables sont créées au premier accès si elles n'existent pas.
     *
     * @param base la base de données
     */
    public DepotBaseDeDonnees(BaseDeDonnees base) {
        this.base = Objects.requireNonNull(base, "La base est obligatoire");
    }

    // Une action à faire dans une transaction, qui peut lever une SQLException.
    @FunctionalInterface
    private interface Travail<R> {
        R faire(Connection connexion) throws SQLException;
    }

    // Ouvre une connexion, exécute le travail dans une transaction, valide ou annule.
    private <R> R enTransaction(String quoi, Travail<R> travail) {
        base.initialiser();
        try (Connection connexion = base.ouvrir()) {
            connexion.setAutoCommit(false);
            try {
                R resultat = travail.faire(connexion);
                connexion.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new PersistanceException("Impossible de " + quoi + " (" + base.description() + ") : "
                    + e.getMessage(), e);
        }
    }

    // ===================================================================== Lecture

    @Override
    public Optional<EtatSauvegarde> charger() {
        return enTransaction("lire la base", connexion -> {
            Optional<MaisonEntite> maison = new MaisonDao(connexion).lire();
            if (maison.isEmpty()) {
                return Optional.empty();
            }
            MaisonEntite m = maison.get();
            if (m.versionFormat() < 1 || m.versionFormat() > EtatSauvegarde.VERSION) {
                throw new PersistanceException("Format de sauvegarde inconnu (version " + m.versionFormat() + ")");
            }
            Lecture lecture = new Lecture(connexion);
            EtatSauvegarde etat = new EtatSauvegarde(m.versionFormat(), texte(m.enregistreLe()),
                    texte(m.instantSimule()), new Preferences(m.theme(), m.langue(), m.tarif(),
                    m.vitesse() == null ? 0 : m.vitesse(), m.modeAssistant()), m.nom(), lecture.pieces(),
                    lecture.scenarios(), lecture.regles(), texte(m.origineHistorique()), lecture.historique());
            log.info("Maison relue depuis la base : {}", base.description());
            return Optional.of(etat);
        });
    }

    /** Lit les tables et reconstruit les objets de l'état sauvegardé. */
    private static final class Lecture {

        private final Connection connexion;
        private final Map<Integer, String> nomsPieces = new HashMap<>();
        private final Map<Integer, String> nomsScenarios = new HashMap<>();
        private final CommandeDao commandes;

        Lecture(Connection connexion) {
            this.connexion = connexion;
            this.commandes = new CommandeDao(connexion);
        }

        List<PieceSauvee> pieces() throws SQLException {
            Map<Integer, List<AppareilSauve>> parPiece = new LinkedHashMap<>();
            List<PieceEntite> pieces = new PieceDao(connexion).trouverTous();
            for (PieceEntite p : pieces) {
                nomsPieces.put(p.id(), p.nom());
                parPiece.put(p.id(), new ArrayList<>());
            }
            for (AppareilEntite a : new AppareilDao(connexion).trouverTous()) {
                parPiece.get(a.pieceId()).add(new AppareilSauve(a.id(), a.type(), a.nom(), a.allume(), a.energieKwh(),
                        a.niveau(), a.consigne(), a.verrouillee(), a.mesure(), a.detection()));
            }
            return pieces.stream().map(p -> new PieceSauvee(p.nom(), parPiece.get(p.id()))).toList();
        }

        List<ScenarioSauve> scenarios() throws SQLException {
            List<ScenarioEntite> scenarios = new ScenarioDao(connexion).trouverTous();
            scenarios.forEach(s -> nomsScenarios.put(s.id(), s.nom()));
            List<ScenarioSauve> resultat = new ArrayList<>();
            for (ScenarioEntite s : scenarios) {
                List<ActionSauvee> actions = new ArrayList<>();
                for (CommandeEntite c : commandes.trouverParScenario(s.id())) {
                    actions.add(action(c));
                }
                resultat.add(new ScenarioSauve(s.nom(), actions, s.heure() == null ? null : s.heure().toString(),
                        s.programmeActif()));
            }
            return resultat;
        }

        List<RegleSauvee> regles() throws SQLException {
            ConditionDao conditions = new ConditionDao(connexion);
            List<RegleSauvee> resultat = new ArrayList<>();
            for (RegleEntite r : new RegleDao(connexion).trouverTous()) {
                CommandeEntite commande = commandes.trouverParRegle(r.id())
                        .orElseThrow(() -> new SQLException("La règle « " + r.nom() + " » n'a pas de commande"));
                resultat.add(new RegleSauvee(r.nom(), arbre(conditions.trouverParRegle(r.id()), r.nom()),
                        action(commande), r.priorite(), r.antiRebondSecondes(), r.active(), r.declenchements(),
                        texte(r.dernierDeclenchement())));
            }
            return resultat;
        }

        List<CreneauSauve> historique() throws SQLException {
            Map<LocalDateTime, Map<Integer, Double>> parCreneau = new TreeMap<>();
            for (ReleveEntite r : new ReleveDao(connexion).trouverTous()) {
                parCreneau.computeIfAbsent(r.debut(), k -> new HashMap<>()).put(r.appareilId(), r.energieKwh());
            }
            List<CreneauSauve> creneaux = new ArrayList<>();
            parCreneau.forEach((debut, energies) -> creneaux.add(new CreneauSauve(debut.toString(), energies)));
            return creneaux;
        }

        // Une ligne de la table « commande » redevient une action sauvegardée.
        ActionSauvee action(CommandeEntite c) throws SQLException {
            return switch (c.type()) {
                case APPAREIL -> new ActionSauvee.SurAppareil(requis(c.appareilId(), "appareil"), c.operation());
                case ZONE -> new ActionSauvee.SurZone(c.pieceId() == null ? null : nomsPieces.get(c.pieceId()),
                        c.operation(), c.types().isEmpty() ? null : c.types());
                case NIVEAU -> new ActionSauvee.Niveau(requis(c.appareilId(), "appareil"),
                        (int) Math.round(requis(c.valeur(), "valeur")));
                case CONSIGNE -> new ActionSauvee.Consigne(requis(c.appareilId(), "appareil"), requis(c.valeur(), "valeur"));
                case SCENARIO -> new ActionSauvee.LancerScenario(nomsScenarios.get(requis(c.scenarioCibleId(), "scénario")));
            };
        }

        // Reconstruit l'arbre des conditions à partir des lignes (parent_id relie chaque nœud à son parent).
        ConditionSauvee arbre(List<ConditionEntite> lignes, String regle) throws SQLException {
            Map<Integer, List<ConditionEntite>> enfants = new HashMap<>();
            ConditionEntite racine = null;
            for (ConditionEntite c : lignes) {
                if (c.parentId() == null) {
                    if (racine != null) {
                        throw new SQLException("La règle « " + regle + " » a plusieurs conditions racines");
                    }
                    racine = c;
                } else {
                    enfants.computeIfAbsent(c.parentId(), k -> new ArrayList<>()).add(c);
                }
            }
            if (racine == null) {
                throw new SQLException("La règle « " + regle + " » n'a pas de condition");
            }
            return noeud(racine, enfants);
        }

        private ConditionSauvee noeud(ConditionEntite c, Map<Integer, List<ConditionEntite>> enfants)
                throws SQLException {
            List<ConditionSauvee> filles = new ArrayList<>();
            for (ConditionEntite fille : enfants.getOrDefault(c.id(), List.of())) {
                filles.add(noeud(fille, enfants));
            }
            return switch (c.type()) {
                case ET -> new ConditionSauvee.Et(filles);
                case OU -> new ConditionSauvee.Ou(filles);
                case NON -> new ConditionSauvee.Non(seule(filles, c));
                case DEPUIS -> new ConditionSauvee.Depuis(seule(filles, c), requis(c.secondes(), "secondes"));
                case HEURE -> new ConditionSauvee.Heure(requis(c.heureDebut(), "début").toString(),
                        requis(c.heureFin(), "fin").toString());
                case SEUIL -> new ConditionSauvee.Seuil(requis(c.appareilId(), "capteur"), c.comparateur(),
                        requis(c.seuil(), "seuil"));
                case DETECTION -> new ConditionSauvee.Detection(requis(c.appareilId(), "capteur"),
                        requis(c.attendue(), "détection attendue"));
                case ETAT -> new ConditionSauvee.EtatDe(requis(c.appareilId(), "appareil"), c.etat());
            };
        }

        private static ConditionSauvee seule(List<ConditionSauvee> filles, ConditionEntite c) throws SQLException {
            if (filles.size() != 1) {
                throw new SQLException("La condition " + c.type() + " n°" + c.id() + " doit avoir une seule condition fille");
            }
            return filles.get(0);
        }
    }

    // ===================================================================== Écriture

    @Override
    public void sauvegarder(EtatSauvegarde etat) {
        Objects.requireNonNull(etat, "L'état est obligatoire");
        enTransaction("enregistrer la maison", connexion -> {
            vider(connexion);
            new Ecriture(connexion).tout(etat);
            return null;
        });
        log.debug("État enregistré dans la base {}", base.description());
    }

    @Override
    public void effacer() {
        enTransaction("effacer la sauvegarde", connexion -> {
            vider(connexion);
            return null;
        });
    }

    @Override
    public String emplacement() {
        return base.description();
    }

    // Vide les tables, des « enfants » vers les « parents » pour respecter les clés étrangères.
    private static void vider(Connection connexion) throws SQLException {
        new CommandeDao(connexion).supprimerTout();
        new RegleDao(connexion).supprimerTout();
        new ScenarioDao(connexion).supprimerTout();
        new ReleveDao(connexion).supprimerTout();
        new AppareilDao(connexion).supprimerTout();
        new PieceDao(connexion).supprimerTout();
        new MaisonDao(connexion).supprimer();
    }

    /** Écrit un état complet dans des tables vides. */
    private static final class Ecriture {

        private final Connection connexion;
        private final Map<String, Integer> idsPieces = new HashMap<>();
        private final Map<String, Integer> idsScenarios = new HashMap<>();
        private final CommandeDao commandes;

        Ecriture(Connection connexion) {
            this.connexion = connexion;
            this.commandes = new CommandeDao(connexion);
        }

        void tout(EtatSauvegarde etat) throws SQLException {
            Preferences p = etat.preferences() == null ? new Preferences(null, null, null, 0, null) : etat.preferences();
            LocalDateTime instant = LocalDateTime.parse(etat.instant());
            new MaisonDao(connexion).ecrire(new MaisonEntite(etat.nomMaison(), etat.version(), instant,
                    etat.origineHistorique() == null ? instant : LocalDateTime.parse(etat.origineHistorique()),
                    etat.enregistreLe() == null ? LocalDateTime.now() : LocalDateTime.parse(etat.enregistreLe()),
                    p.theme(), p.langue(), p.tarif(), p.vitesse(), p.modeAssistant()));
            pieces(etat.pieces());
            scenarios(etat.scenarios());
            regles(etat.regles());
            historique(etat.historique());
        }

        private void pieces(List<PieceSauvee> pieces) throws SQLException {
            PieceDao dao = new PieceDao(connexion);
            List<AppareilEntite> appareils = new ArrayList<>();
            for (int i = 0; i < pieces.size(); i++) {
                PieceSauvee piece = pieces.get(i);
                int pieceId = dao.inserer(new PieceEntite(0, piece.nom(), i));
                idsPieces.put(piece.nom(), pieceId);
                for (int j = 0; j < piece.appareils().size(); j++) {
                    AppareilSauve a = piece.appareils().get(j);
                    appareils.add(new AppareilEntite(a.ref(), pieceId, a.type(), a.nom(), a.allume(),
                            Math.max(0, a.energieKwh()), a.niveau(), a.consigne(), a.verrouillee(), a.mesure(),
                            a.detection(), j));
                }
            }
            new AppareilDao(connexion).insererTous(appareils);
        }

        private void scenarios(List<ScenarioSauve> scenarios) throws SQLException {
            ScenarioDao dao = new ScenarioDao(connexion);
            // D'abord tous les scénarios : une commande peut lancer un scénario enregistré plus loin.
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < scenarios.size(); i++) {
                ScenarioSauve s = scenarios.get(i);
                int id = dao.inserer(new ScenarioEntite(0, s.nom(), s.heure() == null ? null : LocalTime.parse(s.heure()),
                        s.heure() == null ? null : !Boolean.FALSE.equals(s.active()), i));
                idsScenarios.put(s.nom(), id);
                ids.add(id);
            }
            for (int i = 0; i < scenarios.size(); i++) {
                List<ActionSauvee> actions = scenarios.get(i).actions();
                for (int j = 0; j < actions.size(); j++) {
                    commandes.inserer(commande(actions.get(j), ids.get(i), null, j));
                }
            }
        }

        private void regles(List<RegleSauvee> regles) throws SQLException {
            RegleDao dao = new RegleDao(connexion);
            ConditionDao conditions = new ConditionDao(connexion);
            for (int i = 0; i < regles.size(); i++) {
                RegleSauvee r = regles.get(i);
                int id = dao.inserer(new RegleEntite(0, r.nom(), r.priorite(), r.antiRebondSecondes(), r.active(),
                        r.declenchements(), r.dernierDeclenchement() == null ? null
                                : LocalDateTime.parse(r.dernierDeclenchement()), i));
                inserer(conditions, r.condition(), id, null, 0);
                commandes.inserer(commande(r.action(), null, id, 0));
            }
        }

        private void historique(List<CreneauSauve> creneaux) throws SQLException {
            List<ReleveEntite> releves = new ArrayList<>();
            for (CreneauSauve c : creneaux) {
                LocalDateTime debut = LocalDateTime.parse(c.debut());
                c.energies().forEach((appareil, kwh) -> {
                    if (kwh != null && kwh > 0) {
                        releves.add(new ReleveEntite(debut, appareil, kwh));
                    }
                });
            }
            new ReleveDao(connexion).insererTous(releves);
        }

        // Une action sauvegardée devient une ligne de la table « commande ».
        private CommandeEntite commande(ActionSauvee action, Integer scenarioId, Integer regleId, int ordre)
                throws SQLException {
            return switch (action) {
                case ActionSauvee.SurAppareil a -> new CommandeEntite(0, scenarioId, regleId, ordre,
                        CommandeEntite.Type.APPAREIL, a.appareil(), null, a.operation(), null, null, null);
                case ActionSauvee.SurZone z -> new CommandeEntite(0, scenarioId, regleId, ordre, CommandeEntite.Type.ZONE,
                        null, z.piece() == null ? null : requis(idsPieces.get(z.piece()), "pièce « " + z.piece() + " »"),
                        z.operation(), null, null, z.types());
                case ActionSauvee.Niveau n -> new CommandeEntite(0, scenarioId, regleId, ordre, CommandeEntite.Type.NIVEAU,
                        n.appareil(), null, null, (double) n.niveau(), null, null);
                case ActionSauvee.Consigne c -> new CommandeEntite(0, scenarioId, regleId, ordre,
                        CommandeEntite.Type.CONSIGNE, c.appareil(), null, null, c.consigne(), null, null);
                case ActionSauvee.LancerScenario l -> new CommandeEntite(0, scenarioId, regleId, ordre,
                        CommandeEntite.Type.SCENARIO, null, null, null, null,
                        requis(idsScenarios.get(l.scenario()), "scénario « " + l.scenario() + " »"), null);
            };
        }

        // Insère un nœud de condition puis, récursivement, ses conditions filles.
        private void inserer(ConditionDao dao, ConditionSauvee condition, int regleId, Integer parentId, int ordre)
                throws SQLException {
            switch (condition) {
                case ConditionSauvee.Et et -> {
                    int id = dao.inserer(noeud(regleId, parentId, ordre, ConditionEntite.Type.ET));
                    for (int i = 0; i < et.conditions().size(); i++) {
                        inserer(dao, et.conditions().get(i), regleId, id, i);
                    }
                }
                case ConditionSauvee.Ou ou -> {
                    int id = dao.inserer(noeud(regleId, parentId, ordre, ConditionEntite.Type.OU));
                    for (int i = 0; i < ou.conditions().size(); i++) {
                        inserer(dao, ou.conditions().get(i), regleId, id, i);
                    }
                }
                case ConditionSauvee.Non non -> {
                    int id = dao.inserer(noeud(regleId, parentId, ordre, ConditionEntite.Type.NON));
                    inserer(dao, non.condition(), regleId, id, 0);
                }
                case ConditionSauvee.Depuis d -> {
                    int id = dao.inserer(new ConditionEntite(0, regleId, parentId, ordre, ConditionEntite.Type.DEPUIS,
                            null, null, null, null, null, null, null, d.secondes()));
                    inserer(dao, d.condition(), regleId, id, 0);
                }
                case ConditionSauvee.Heure h -> dao.inserer(new ConditionEntite(0, regleId, parentId, ordre,
                        ConditionEntite.Type.HEURE, null, null, null, null, null, LocalTime.parse(h.debut()),
                        LocalTime.parse(h.fin()), null));
                case ConditionSauvee.Seuil s -> dao.inserer(new ConditionEntite(0, regleId, parentId, ordre,
                        ConditionEntite.Type.SEUIL, s.capteur(), s.comparateur(), s.seuil(), null, null, null, null, null));
                case ConditionSauvee.Detection d -> dao.inserer(new ConditionEntite(0, regleId, parentId, ordre,
                        ConditionEntite.Type.DETECTION, d.capteur(), null, null, d.attendue(), null, null, null, null));
                case ConditionSauvee.EtatDe e -> dao.inserer(new ConditionEntite(0, regleId, parentId, ordre,
                        ConditionEntite.Type.ETAT, e.appareil(), null, null, null, e.etat(), null, null, null));
            }
        }

        private static ConditionEntite noeud(int regleId, Integer parentId, int ordre, ConditionEntite.Type type) {
            return new ConditionEntite(0, regleId, parentId, ordre, type, null, null, null, null, null, null, null, null);
        }
    }

    // ===================================================================== Outils

    private static <T> T requis(T valeur, String quoi) throws SQLException {
        if (valeur == null) {
            throw new SQLException("Donnée manquante : " + quoi);
        }
        return valeur;
    }

    private static String texte(LocalDateTime instant) {
        return instant == null ? null : instant.toString();
    }
}
