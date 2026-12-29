package ma.projet.maisonconnectee.securite;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.persistance.PersistanceException;
import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.persistance.bd.RoleDao;
import ma.projet.maisonconnectee.persistance.bd.UtilisateurDao;
import ma.projet.maisonconnectee.persistance.bd.UtilisateurEntite;

/**
 * Les comptes de l'application : connexion et gestion des comptes (CRUD), enregistrés dans la
 * base de données (tables {@code role} et {@code utilisateur}).
 *
 * <p><b>Règles de gestion :</b>
 * <ul>
 *   <li>les mots de passe sont hachés ({@link HacheurMotDePasse}), jamais enregistrés en clair ;</li>
 *   <li>un mot de passe a au moins 8 caractères, dont une lettre et un chiffre ;</li>
 *   <li>après {@value #ECHECS_MAX} échecs de connexion de suite, le compte est <b>bloqué</b> :
 *       seul un administrateur peut le réactiver ;</li>
 *   <li>l'identifiant est unique ; on ne peut pas supprimer son propre compte ;</li>
 *   <li>il reste toujours au moins un administrateur actif (on ne peut ni supprimer, ni
 *       désactiver, ni rétrograder le dernier).</li>
 * </ul>
 * Toutes les opérations de gestion vérifient que le demandeur a la permission
 * {@link Permission#ADMINISTRER} : le contrôle d'accès est fait ici, pas seulement à l'écran.
 */
public class ServiceUtilisateurs {

    /** Nombre d'échecs de connexion de suite qui bloque le compte. */
    public static final int ECHECS_MAX = 5;

    /** Compte de test administrateur, créé au premier lancement. */
    public static final String ADMIN_IDENTIFIANT = "admin";
    /** Mot de passe du compte de test administrateur (à changer en production). */
    public static final String ADMIN_MOT_DE_PASSE = "Admin2026";
    /** Compte de test habitant, créé au premier lancement. */
    public static final String HABITANT_IDENTIFIANT = "habitant";
    /** Mot de passe du compte de test habitant. */
    public static final String HABITANT_MOT_DE_PASSE = "Habitant2026";

    private static final Logger log = LoggerFactory.getLogger(ServiceUtilisateurs.class);
    private static final Pattern IDENTIFIANT = Pattern.compile("[a-zA-Z0-9._-]{3,40}");
    private static final Pattern LETTRE = Pattern.compile("\\p{L}");
    private static final Pattern CHIFFRE = Pattern.compile("\\d");

    private final BaseDeDonnees base;

    /**
     * Crée le service.
     *
     * @param base la base où sont rangés les comptes
     */
    public ServiceUtilisateurs(BaseDeDonnees base) {
        this.base = Objects.requireNonNull(base, "La base est obligatoire");
    }

    /**
     * Crée les tables si besoin, les deux rôles, et les comptes de test s'il n'y a encore
     * aucun compte (premier lancement).
     *
     * @throws PersistanceException si la base est injoignable
     */
    public void initialiser() {
        base.initialiser();
        executer(connexion -> {
            RoleDao roles = new RoleDao(connexion);
            roles.creerSiAbsent(Role.ADMINISTRATEUR.name(), "Administrateur");
            roles.creerSiAbsent(Role.HABITANT.name(), "Habitant");
            UtilisateurDao dao = new UtilisateurDao(connexion);
            if (dao.compter() == 0) {
                LocalDateTime maintenant = LocalDateTime.now().withNano(0);
                dao.inserer(new UtilisateurEntite(0, ADMIN_IDENTIFIANT, "Administrateur", Role.ADMINISTRATEUR.name(),
                        HacheurMotDePasse.hacher(ADMIN_MOT_DE_PASSE), true, 0, maintenant, null));
                dao.inserer(new UtilisateurEntite(0, HABITANT_IDENTIFIANT, "Habitant", Role.HABITANT.name(),
                        HacheurMotDePasse.hacher(HABITANT_MOT_DE_PASSE), true, 0, maintenant, null));
                log.info("Comptes de test créés : « {} » et « {} »", ADMIN_IDENTIFIANT, HABITANT_IDENTIFIANT);
            }
            return null;
        });
    }

    // ----- Connexion -----

    /**
     * Connecte un compte.
     *
     * @param identifiant l'identifiant saisi
     * @param motDePasse  le mot de passe saisi
     * @return le compte connecté
     * @throws AuthentificationException si la connexion est refusée (le message dit pourquoi,
     *                                   sans révéler si c'est l'identifiant ou le mot de passe qui est faux)
     */
    public Utilisateur connecter(String identifiant, String motDePasse) {
        if (identifiant == null || identifiant.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            throw new AuthentificationException(Messages.t("connexion.champsVides"));
        }
        // Le refus est levé APRÈS la transaction : sinon l'échec compté serait annulé avec elle.
        Tentative tentative = executer(connexion -> {
            UtilisateurDao dao = new UtilisateurDao(connexion);
            UtilisateurEntite compte = dao.trouverParIdentifiant(identifiant.strip()).orElse(null);
            if (compte == null) {
                // On hache quand même : la durée de réponse ne révèle pas si le compte existe.
                HacheurMotDePasse.verifier(motDePasse, HacheurMotDePasse.hacher("leurre"));
                log.warn("Connexion refusée : identifiant inconnu « {} »", identifiant.strip());
                return Tentative.refus(Messages.t("connexion.incorrect"));
            }
            if (!compte.actif()) {
                log.warn("Connexion refusée : compte « {} » désactivé ou bloqué", compte.identifiant());
                return Tentative.refus(Messages.t("connexion.bloque"));
            }
            if (!HacheurMotDePasse.verifier(motDePasse, compte.motDePasse())) {
                int echecs = compte.echecsConnexion() + 1;
                boolean bloque = echecs >= ECHECS_MAX;
                dao.enregistrerTentative(compte.id(), echecs, !bloque, null);
                log.warn("Mot de passe faux pour « {} » ({} échec(s) de suite){}", compte.identifiant(), echecs,
                        bloque ? " : compte bloqué" : "");
                return Tentative.refus(bloque ? Messages.t("connexion.bloque")
                        : Messages.t("connexion.incorrectRestant", ECHECS_MAX - echecs));
            }
            LocalDateTime maintenant = LocalDateTime.now().withNano(0);
            dao.enregistrerTentative(compte.id(), 0, true, maintenant);
            log.info("Connexion de « {} » ({})", compte.identifiant(), compte.roleCode());
            return new Tentative(versUtilisateur(compte, maintenant), null);
        });
        if (tentative.utilisateur() == null) {
            throw new AuthentificationException(tentative.refus());
        }
        return tentative.utilisateur();
    }

    /** Le résultat d'une tentative de connexion : le compte, ou la raison du refus. */
    private record Tentative(Utilisateur utilisateur, String refus) {
        static Tentative refus(String raison) {
            return new Tentative(null, raison);
        }
    }

    // ----- Gestion des comptes (CRUD), réservée aux administrateurs -----

    /**
     * Liste tous les comptes.
     *
     * @param demandeur le compte connecté
     * @return les comptes, par identifiant
     * @throws AccesRefuseException si le demandeur n'est pas administrateur
     */
    public List<Utilisateur> lister(Utilisateur demandeur) {
        verifierAdmin(demandeur);
        return executer(connexion -> new UtilisateurDao(connexion).trouverTous().stream()
                .map(e -> versUtilisateur(e, e.derniereConnexion())).toList());
    }

    /**
     * Crée un compte.
     *
     * @param demandeur   le compte connecté
     * @param identifiant l'identifiant de connexion (3 à 40 lettres, chiffres, « . », « _ », « - »)
     * @param nomComplet  le nom affiché
     * @param role        le rôle
     * @param motDePasse  le mot de passe (au moins 8 caractères, une lettre et un chiffre)
     * @return le compte créé
     * @throws AccesRefuseException     si le demandeur n'est pas administrateur
     * @throws IllegalArgumentException si une donnée est invalide ou l'identifiant déjà pris
     */
    public Utilisateur creer(Utilisateur demandeur, String identifiant, String nomComplet, Role role,
                             String motDePasse) {
        verifierAdmin(demandeur);
        String id = identifiant == null ? "" : identifiant.strip();
        if (!IDENTIFIANT.matcher(id).matches()) {
            throw new IllegalArgumentException(Messages.t("utilisateurs.identifiantInvalide"));
        }
        String nom = nomValide(nomComplet);
        Objects.requireNonNull(role, Messages.t("utilisateurs.roleObligatoire"));
        verifierMotDePasse(motDePasse);
        return executer(connexion -> {
            UtilisateurDao dao = new UtilisateurDao(connexion);
            if (dao.trouverParIdentifiant(id).isPresent()) {
                throw new IllegalArgumentException(Messages.t("utilisateurs.identifiantPris", id));
            }
            LocalDateTime maintenant = LocalDateTime.now().withNano(0);
            int numero = dao.inserer(new UtilisateurEntite(0, id, nom, role.name(), HacheurMotDePasse.hacher(motDePasse),
                    true, 0, maintenant, null));
            log.info("Compte « {} » ({}) créé par « {} »", id, role, demandeur.identifiant());
            return new Utilisateur(numero, id, nom, role, true, null);
        });
    }

    /**
     * Modifie un compte. L'identifiant ne change pas.
     *
     * @param demandeur        le compte connecté
     * @param id               le numéro du compte à modifier
     * @param nomComplet       le nouveau nom affiché
     * @param role             le nouveau rôle
     * @param actif            {@code true} pour activer (ou débloquer) le compte
     * @param nouveauMotDePasse un nouveau mot de passe, ou vide / {@code null} pour garder l'ancien
     * @return le compte modifié
     * @throws AccesRefuseException     si le demandeur n'est pas administrateur
     * @throws IllegalArgumentException si une donnée est invalide, le compte introuvable, ou si
     *                                  c'était le dernier administrateur actif
     */
    public Utilisateur modifier(Utilisateur demandeur, int id, String nomComplet, Role role, boolean actif,
                                String nouveauMotDePasse) {
        verifierAdmin(demandeur);
        String nom = nomValide(nomComplet);
        Objects.requireNonNull(role, Messages.t("utilisateurs.roleObligatoire"));
        boolean changerMotDePasse = nouveauMotDePasse != null && !nouveauMotDePasse.isEmpty();
        if (changerMotDePasse) {
            verifierMotDePasse(nouveauMotDePasse);
        }
        return executer(connexion -> {
            UtilisateurDao dao = new UtilisateurDao(connexion);
            UtilisateurEntite ancien = dao.trouverParId(id)
                    .orElseThrow(() -> new IllegalArgumentException(Messages.t("utilisateurs.introuvable")));
            boolean perdAdmin = Role.ADMINISTRATEUR.name().equals(ancien.roleCode()) && ancien.actif()
                    && (role != Role.ADMINISTRATEUR || !actif);
            if (perdAdmin && dao.compterActifs(Role.ADMINISTRATEUR.name()) <= 1) {
                throw new IllegalArgumentException(Messages.t("utilisateurs.dernierAdmin"));
            }
            String empreinte = changerMotDePasse ? HacheurMotDePasse.hacher(nouveauMotDePasse) : ancien.motDePasse();
            // Réactiver un compte bloqué remet le compteur d'échecs à zéro.
            int echecs = actif ? 0 : ancien.echecsConnexion();
            UtilisateurEntite nouveau = ancien.avec(nom, role.name(), actif, empreinte, echecs);
            dao.modifier(nouveau);
            log.info("Compte « {} » modifié par « {} »", ancien.identifiant(), demandeur.identifiant());
            return versUtilisateur(nouveau, nouveau.derniereConnexion());
        });
    }

    /**
     * Supprime un compte.
     *
     * @param demandeur le compte connecté
     * @param id        le numéro du compte à supprimer
     * @throws AccesRefuseException     si le demandeur n'est pas administrateur
     * @throws IllegalArgumentException si c'est son propre compte, le dernier administrateur
     *                                  actif, ou un compte introuvable
     */
    public void supprimer(Utilisateur demandeur, int id) {
        verifierAdmin(demandeur);
        if (demandeur.id() == id) {
            throw new IllegalArgumentException(Messages.t("utilisateurs.pasSoiMeme"));
        }
        executer(connexion -> {
            UtilisateurDao dao = new UtilisateurDao(connexion);
            UtilisateurEntite compte = dao.trouverParId(id)
                    .orElseThrow(() -> new IllegalArgumentException(Messages.t("utilisateurs.introuvable")));
            if (Role.ADMINISTRATEUR.name().equals(compte.roleCode()) && compte.actif()
                    && dao.compterActifs(Role.ADMINISTRATEUR.name()) <= 1) {
                throw new IllegalArgumentException(Messages.t("utilisateurs.dernierAdmin"));
            }
            dao.supprimer(id);
            log.info("Compte « {} » supprimé par « {} »", compte.identifiant(), demandeur.identifiant());
            return null;
        });
    }

    // ----- Outils -----

    /**
     * Vérifie qu'un mot de passe respecte la règle : au moins 8 caractères, dont une lettre et
     * un chiffre.
     *
     * @param motDePasse le mot de passe
     * @throws IllegalArgumentException s'il est trop faible
     */
    public static void verifierMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < 8 || !LETTRE.matcher(motDePasse).find()
                || !CHIFFRE.matcher(motDePasse).find()) {
            throw new IllegalArgumentException(Messages.t("utilisateurs.motDePasseFaible"));
        }
    }

    private static String nomValide(String nomComplet) {
        if (nomComplet == null || nomComplet.isBlank()) {
            throw new IllegalArgumentException(Messages.t("utilisateurs.nomObligatoire"));
        }
        if (nomComplet.strip().length() > 100) {
            throw new IllegalArgumentException(Messages.t("utilisateurs.nomTropLong"));
        }
        return nomComplet.strip();
    }

    private static void verifierAdmin(Utilisateur demandeur) {
        if (demandeur == null) {
            throw new AccesRefuseException(null, Permission.ADMINISTRER);
        }
        demandeur.verifier(Permission.ADMINISTRER);
    }

    private static Utilisateur versUtilisateur(UtilisateurEntite e, LocalDateTime derniereConnexion) {
        return new Utilisateur(e.id(), e.identifiant(), e.nomComplet(), Role.valueOf(e.roleCode()), e.actif(),
                derniereConnexion);
    }

    /** Un travail sur la base, dans une transaction. */
    @FunctionalInterface
    private interface Travail<R> {
        R faire(Connection connexion) throws SQLException;
    }

    // Ouvre une connexion, fait le travail dans une transaction : tout est enregistré, ou rien.
    private <R> R executer(Travail<R> travail) {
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
            throw new PersistanceException(Messages.t("utilisateurs.erreurBase", e.getMessage()), e);
        }
    }
}
