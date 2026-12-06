package ma.projet.maisonconnectee.agent;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;

/**
 * Les familles d'appareils dont on parle dans une phrase : « les lumières », « le chauffage »,
 * « les volets »... (T9.1).
 *
 * <p>Une famille regroupe un ou plusieurs {@link TypeAppareil} (« lumière » = lampe simple et
 * lampe à variateur) et connaît les mots qui la désignent. Son {@link #getId() identifiant} est
 * celui que l'agent Claude utilise dans ses appels d'outils.
 */
public enum Famille {

    LUMIERE("lumiere", "les lumières", Set.of(TypeAppareil.LAMPE, TypeAppareil.LAMPE_VARIABLE),
            "lumiere", "lampe", "eclairage", "luminaire", "lustre", "ampoule"),
    CHAUFFAGE("chauffage", "le chauffage", Set.of(TypeAppareil.CHAUFFAGE),
            "chauffage", "radiateur", "chauffe"),
    CLIMATISATION("climatisation", "la climatisation", Set.of(TypeAppareil.CLIMATISEUR),
            "clim", "climatisation", "climatiseur"),
    THERMOSTAT("thermostat", "le thermostat", Set.of(TypeAppareil.THERMOSTAT), "thermostat"),
    VOLET("volet", "les volets", Set.of(TypeAppareil.VOLET), "volet", "store", "rideau"),
    VENTILATION("ventilation", "la ventilation", Set.of(TypeAppareil.VENTILATEUR), "ventilateur", "ventilation", "vmc", "ventilo"),
    PRISE("prise", "les prises", Set.of(TypeAppareil.PRISE), "prise"),
    CAMERA("camera", "les caméras", Set.of(TypeAppareil.CAMERA), "camera", "surveillance"),
    ALARME("alarme", "l'alarme", Set.of(TypeAppareil.ALARME), "alarme", "sirene"),
    SERRURE("serrure", "la porte", Set.of(TypeAppareil.SERRURE), "porte", "serrure");

    private final String id;
    private final String libelle;
    private final Set<TypeAppareil> types;
    private final List<String> motsCles;

    Famille(String id, String libelle, Set<TypeAppareil> types, String... motsCles) {
        this.id = id;
        this.libelle = libelle;
        this.types = EnumSet.copyOf(types);
        this.motsCles = List.of(motsCles);
    }

    /**
     * Retourne l'identifiant utilisé dans les appels d'outils.
     *
     * @return par exemple {@code "lumiere"}
     */
    public String getId() {
        return id;
    }

    /**
     * Retourne le nom de la famille, avec son article, pour les phrases de l'assistant.
     *
     * @return par exemple {@code "les lumières"}
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * Indique si un appareil fait partie de la famille.
     *
     * @param appareil l'appareil
     * @return {@code true} si son type est dans la famille
     */
    public boolean contient(Appareil appareil) {
        return types.contains(appareil.getType());
    }

    /**
     * Retourne les mots qui désignent la famille.
     *
     * @return par exemple {@code [lumiere, lampe, eclairage...]}
     */
    public List<String> getMotsCles() {
        return motsCles;
    }

    /**
     * Retrouve une famille par son identifiant.
     *
     * @param id par exemple {@code "volet"} (les majuscules et les accents sont ignorés)
     * @return la famille, ou {@link Optional#empty()}
     */
    public static Optional<Famille> parId(String id) {
        String cherche = Texte.normaliser(id);
        return Arrays.stream(values()).filter(f -> f.id.equals(cherche)).findFirst();
    }

    /**
     * Trouve les familles citées dans une phrase.
     *
     * @param mots les mots normalisés de la phrase
     * @return les familles citées, dans l'ordre de l'enum
     */
    public static Set<Famille> citees(List<String> mots) {
        Set<Famille> resultat = EnumSet.noneOf(Famille.class);
        for (Famille famille : values()) {
            if (famille.motsCles.stream().anyMatch(cle -> Texte.contientMot(mots, cle))) {
                resultat.add(famille);
            }
        }
        return resultat;
    }

    /**
     * Les identifiants de toutes les familles, pour décrire un paramètre d'outil.
     *
     * @return par exemple {@code [lumiere, chauffage, ...]}
     */
    public static List<String> identifiants() {
        return Arrays.stream(values()).map(Famille::getId).toList();
    }
}
