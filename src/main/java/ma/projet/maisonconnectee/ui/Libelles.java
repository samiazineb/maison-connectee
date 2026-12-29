package ma.projet.maisonconnectee.ui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import javafx.util.StringConverter;

import ma.projet.maisonconnectee.consommation.Periode;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.consommation.TarifHeuresCreuses;
import ma.projet.maisonconnectee.consommation.TarifUnique;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Action;
import ma.projet.maisonconnectee.domain.action.ActionAppareil;
import ma.projet.maisonconnectee.domain.action.ActionZone;
import ma.projet.maisonconnectee.domain.action.FabriqueActions.ModeleAction;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.domain.action.ReglerConsigneAction;
import ma.projet.maisonconnectee.domain.action.ReglerNiveauAction;
import ma.projet.maisonconnectee.domain.actionneur.ActionneurReglable;
import ma.projet.maisonconnectee.domain.actionneur.Alarme;
import ma.projet.maisonconnectee.domain.actionneur.Camera;
import ma.projet.maisonconnectee.domain.actionneur.LampeVariable;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.actionneur.Ventilateur;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.domain.capacite.Variable;
import ma.projet.maisonconnectee.domain.capteur.CapteurBinaire;
import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.regle.Regle;
import ma.projet.maisonconnectee.regle.condition.Comparateur;
import ma.projet.maisonconnectee.regle.condition.Condition;
import ma.projet.maisonconnectee.regle.condition.ConditionComposee;
import ma.projet.maisonconnectee.regle.condition.ConditionDepuis;
import ma.projet.maisonconnectee.regle.condition.ConditionDetection;
import ma.projet.maisonconnectee.regle.condition.ConditionEt;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionHeure;
import ma.projet.maisonconnectee.regle.condition.ConditionNon;
import ma.projet.maisonconnectee.regle.condition.ConditionOu;
import ma.projet.maisonconnectee.regle.condition.ConditionSeuil;
import ma.projet.maisonconnectee.scenario.Scenario;

/**
 * Traduit les objets du domaine pour l'interface (T11.2).
 *
 * <p>Le domaine (appareils, règles, scénarios) décrit ses objets en français avec
 * {@code decrire()} : c'est pratique pour les journaux et les tests, mais l'interface doit
 * parler la langue choisie. Cette classe refait ces descriptions avec les textes traduits de
 * {@link Messages}, sans toucher au domaine. Les {@code switch} sur le <b>type</b> de l'objet
 * (Java 21) choisissent la bonne phrase pour chaque sorte d'action ou de condition.
 *
 * <p>Les noms donnés par l'utilisateur (pièces, appareils, scénarios, règles) ne sont jamais
 * traduits.
 */
public final class Libelles {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private Libelles() {
        // Classe utilitaire.
    }

    // ----- Petits éléments -----

    /**
     * Met un nom entre guillemets, à la façon de la langue : « Salon », “Salon”…
     *
     * @param nom le nom
     * @return le nom cité
     */
    public static String cite(String nom) {
        return Messages.t("cite", nom);
    }

    /**
     * Écrit un nombre avec au plus quelques décimales, sans zéros inutiles, avec le séparateur
     * décimal de la langue (21,5 en français, 21.5 en anglais).
     *
     * @param valeur    le nombre
     * @param decimales le nombre maximal de décimales
     * @return le nombre écrit
     */
    public static String nombre(double valeur, int decimales) {
        NumberFormat format = NumberFormat.getNumberInstance(Messages.locale());
        format.setMaximumFractionDigits(decimales);
        format.setMinimumFractionDigits(0);
        format.setGroupingUsed(false);
        return format.format(BigDecimal.valueOf(valeur).setScale(decimales, RoundingMode.HALF_UP));
    }

    /**
     * Traduit un type d'appareil.
     *
     * @param type le type
     * @return par exemple « Lampe à variateur » ou « Dimmable lamp »
     */
    public static String type(TypeAppareil type) {
        return Messages.t("type." + type.name());
    }

    /**
     * Traduit une opération (le verbe d'une action).
     *
     * @param operation l'opération
     * @return par exemple « Allumer » ou « Turn on »
     */
    public static String operation(Operation operation) {
        return Messages.t("operation." + operation.name());
    }

    /**
     * Traduit l'état allumé / éteint.
     *
     * @param etat l'état
     * @return par exemple « allumé »
     */
    public static String etat(EtatAppareil etat) {
        return Messages.t("etat." + etat.name());
    }

    /**
     * Traduit une priorité de règle.
     *
     * @param priorite la priorité
     * @return par exemple « Haute »
     */
    public static String priorite(Priorite priorite) {
        return Messages.t("priorite." + priorite.name());
    }

    /**
     * Écrit une durée courte : 10 min, 1 h, 1 h 30.
     *
     * @param duree la durée
     * @return la durée écrite
     */
    public static String duree(Duration duree) {
        long minutes = duree.toMinutes();
        if (minutes < 60) {
            return Messages.t("duree.minutes", minutes);
        }
        long heures = minutes / 60;
        long reste = minutes % 60;
        return reste == 0 ? Messages.t("duree.heures", heures)
                : Messages.t("duree.heures.minutes", heures, String.format("%02d", reste));
    }

    /**
     * Traduit le nom d'un tarif.
     *
     * @param tarif le tarif
     * @return par exemple « Tarif unique »
     */
    public static String tarif(Tarif tarif) {
        return switch (tarif) {
            case TarifUnique u -> Messages.t("tarif.unique");
            case TarifHeuresCreuses h -> Messages.t("tarif.heuresCreuses");
            default -> tarif.getNom();
        };
    }

    /**
     * Décrit les prix d'un tarif.
     *
     * @param tarif le tarif
     * @return par exemple « 1.20 MAD/kWh à toute heure »
     */
    public static String descriptionTarif(Tarif tarif) {
        return switch (tarif) {
            case TarifUnique u -> Messages.t("tarif.unique.description", String.format(Locale.ROOT, "%.2f", u.prix()));
            case TarifHeuresCreuses h -> Messages.t("tarif.heuresCreuses.description",
                    String.format(Locale.ROOT, "%.2f", h.prixPleines()), String.format(Locale.ROOT, "%.2f", h.prixCreuses()),
                    h.debutCreuses().format(HEURE), h.finCreuses().format(HEURE));
            default -> tarif.decrire();
        };
    }

    /**
     * Traduit une période de l'écran « Consommation ».
     *
     * @param periode la période
     * @return par exemple « Aujourd'hui »
     */
    public static String periode(Periode periode) {
        return Messages.t("periode." + periode.name());
    }

    // ----- Appareils -----

    /**
     * Décrit l'état détaillé d'un appareil (intensité, ouverture, consigne, mesure…).
     *
     * @param a l'appareil
     * @return un texte court, ou une chaîne vide
     */
    public static String details(Appareil a) {
        return switch (a) {
            case LampeVariable l -> Messages.t("details.intensite", l.getNiveau());
            case Ventilateur v -> Messages.t("details.vitesse", v.getNiveau());
            case Volet v -> v.estFerme() ? Messages.t("details.volet.ferme")
                    : v.getNiveau() == Variable.NIVEAU_MAX ? Messages.t("details.volet.ouvert")
                    : Messages.t("details.volet.ouvertA", v.getNiveau());
            case Serrure s -> Messages.t(s.estVerrouillee() ? "details.verrouillee" : "details.deverrouillee");
            case Alarme al -> al.estDeclenchee() ? Messages.t("details.sirene")
                    : Messages.t(al.estAllume() ? "details.armee" : "details.desarmee");
            case Camera c -> c.estAllume() ? Messages.t("details.enregistre") : "";
            case ActionneurReglable r -> Messages.t("details.consigne", nombre(r.getValeurCible(), 1), r.getUnite());
            case CapteurBinaire c -> detection(c, c.getMesure());
            default -> a.getDetails();
        };
    }

    /**
     * Traduit ce que mesure un capteur binaire : « mouvement détecté », « fermé », « air sain »…
     *
     * @param capteur   le capteur
     * @param detection la détection
     * @return le texte traduit
     */
    public static String detection(CapteurBinaire capteur, boolean detection) {
        String genre = switch (capteur.getType()) {
            case CAPTEUR_MOUVEMENT -> "mouvement";
            case CAPTEUR_OUVERTURE -> "ouverture";
            case DETECTEUR_FUMEE -> "fumee";
            default -> "autre";
        };
        return Messages.t("detection." + genre + "." + detection);
    }

    // Libellés français des modèles d'actions de la FabriqueActions -> clé de traduction.
    private static final Map<String, String> MODELES = Map.ofEntries(
            Map.entry("Régler le niveau", "modele.niveau"),
            Map.entry("Régler la consigne", "modele.consigne"),
            Map.entry("Allumer les lampes", "modele.allumerLampes"),
            Map.entry("Éteindre les lampes", "modele.eteindreLampes"),
            Map.entry("Ouvrir les volets", "modele.ouvrirVolets"),
            Map.entry("Fermer les volets", "modele.fermerVolets"),
            Map.entry("Éteindre le chauffage et la clim", "modele.eteindreChauffage"),
            Map.entry("Tout éteindre", "modele.toutEteindre"),
            Map.entry("Lancer le scénario", "modele.lancerScenario"));

    /**
     * Traduit le libellé d'un modèle d'action proposé dans une liste (« Allumer les lampes »…).
     *
     * @param modele le modèle
     * @return le libellé traduit
     */
    public static String modeleAction(ModeleAction modele) {
        String cle = MODELES.get(modele.libelle());
        if (cle != null) {
            return Messages.t(cle);
        }
        for (Operation operation : Operation.values()) {
            if (operation.getVerbe().equals(modele.libelle())) {
                return operation(operation);
            }
        }
        return modele.libelle();
    }

    /**
     * Convertisseur pour afficher des valeurs traduites dans une liste déroulante.
     *
     * @param texte  la traduction d'une valeur, par exemple {@code Libelles::priorite}
     * @param <T>    le type des valeurs
     * @return le convertisseur (texte seulement, pas de saisie)
     */
    public static <T> StringConverter<T> convertisseur(Function<T, String> texte) {
        return new StringConverter<>() {
            @Override
            public String toString(T valeur) {
                return valeur == null ? "" : texte.apply(valeur);
            }

            @Override
            public T fromString(String chaine) {
                return null;
            }
        };
    }

    /**
     * Convertisseur pour afficher les modèles d'actions traduits dans une liste déroulante.
     *
     * @return le convertisseur (texte seulement, pas de saisie)
     */
    public static StringConverter<ModeleAction> convertisseurModeles() {
        return new StringConverter<>() {
            @Override
            public String toString(ModeleAction modele) {
                return modele == null ? "" : modeleAction(modele);
            }

            @Override
            public ModeleAction fromString(String texte) {
                return null;
            }
        };
    }

    // ----- Actions, conditions, règles -----

    /**
     * Décrit une action dans la langue de l'interface.
     *
     * @param action l'action
     * @return par exemple « Allumer « Lampadaire » »
     */
    public static String action(Action action) {
        return switch (action) {
            case ActionAppareil a -> Messages.t("action.appareil", operation(a.getOperation()),
                    cite(a.getAppareil().getNom()));
            case ActionZone z -> Messages.t("action.zone", operation(z.getOperation()), types(z.getTypes()),
                    z.getZone().getNom());
            case ReglerNiveauAction<?> n -> Messages.t("action.niveau", cite(n.getAppareil().getNom()), n.getNiveau());
            case ReglerConsigneAction<?> c -> Messages.t("action.consigne", cite(c.getAppareil().getNom()),
                    nombre(c.getConsigne(), 1), c.getAppareil().getUnite());
            case Scenario s -> Messages.t("action.scenario", cite(s.getNom()));
            default -> action.decrire();
        };
    }

    private static String types(Set<TypeAppareil> types) {
        if (types.size() == TypeAppareil.values().length) {
            return Messages.t("action.zone.tout");
        }
        return types.stream().map(t -> type(t).toLowerCase(Messages.locale())).collect(Collectors.joining(", "));
    }

    /**
     * Décrit une condition (et ses sous-conditions) dans la langue de l'interface.
     *
     * @param condition la condition
     * @return par exemple « « Mouvement couloir » : mouvement détecté ET heure entre 22:00 et 06:00 »
     */
    public static String condition(Condition condition) {
        return switch (condition) {
            case ConditionEt et -> joindre(et, Messages.t("condition.et"));
            case ConditionOu ou -> joindre(ou, Messages.t("condition.ou"));
            case ConditionNon non -> Messages.t("condition.non") + " " + dans(non.getCondition());
            case ConditionDepuis d -> Messages.t("condition.depuis", dans(d.getCondition()), duree(d.getDuree()));
            case ConditionHeure h -> Messages.t("condition.heure", h.getDebut().format(HEURE), h.getFin().format(HEURE));
            case ConditionSeuil s -> cite(s.getCapteur().getNom()) + " " + symbole(s.getComparateur()) + " "
                    + nombre(s.getSeuil(), 2) + (s.getCapteur().getUnite().isEmpty() ? "" : " " + s.getCapteur().getUnite());
            case ConditionDetection d -> cite(d.getCapteur().getNom()) + " : "
                    + detection(d.getCapteur(), d.isDetectionAttendue());
            case ConditionEtatAppareil e -> cite(e.getAppareil().getNom()) + " : " + etat(e.getEtatAttendu());
            default -> condition.decrire();
        };
    }

    /**
     * Décrit une règle : « SI … ALORS … ».
     *
     * @param regle la règle
     * @return la description traduite
     */
    public static String regle(Regle regle) {
        return Messages.t("regle.si") + " " + condition(regle.getCondition()) + " "
                + Messages.t("regle.alors") + " " + action(regle.getAction());
    }

    /**
     * Retourne le symbole d'un comparateur (identique dans toutes les langues).
     *
     * @param comparateur le comparateur
     * @return par exemple « > »
     */
    public static String symbole(Comparateur comparateur) {
        return comparateur.getSymbole();
    }

    private static String joindre(ConditionComposee composee, String operateur) {
        return composee.getConditions().stream().map(Libelles::dans).collect(Collectors.joining(" " + operateur + " "));
    }

    private static String dans(Condition c) {
        return c instanceof ConditionComposee ? "(" + condition(c) + ")" : condition(c);
    }

    /**
     * Crée un convertisseur d'affichage pour une liste déroulante : la valeur {@code null}
     * (« pas de filtre ») est affichée avec le texte donné.
     *
     * @param texte  le texte d'une valeur
     * @param siVide le texte de la valeur {@code null}, par exemple « Toutes les pièces »
     * @param <T>    le type des valeurs
     * @return le convertisseur
     */
    public static <T> StringConverter<T> convertisseur(Function<T, String> texte, String siVide) {
        return new StringConverter<>() {
            @Override
            public String toString(T valeur) {
                return valeur == null ? siVide : texte.apply(valeur);
            }

            @Override
            public T fromString(String chaine) {
                return null;
            }
        };
    }
}
