package ma.projet.maisonconnectee.agent;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ma.projet.maisonconnectee.agent.outil.OutilCapteurs;
import ma.projet.maisonconnectee.agent.outil.OutilCommande;
import ma.projet.maisonconnectee.agent.outil.OutilConseils;
import ma.projet.maisonconnectee.agent.outil.OutilConsommation;
import ma.projet.maisonconnectee.agent.outil.OutilEtat;
import ma.projet.maisonconnectee.agent.outil.OutilListeScenarios;
import ma.projet.maisonconnectee.agent.outil.OutilNiveau;
import ma.projet.maisonconnectee.agent.outil.OutilScenario;
import ma.projet.maisonconnectee.agent.outil.OutilTemperature;
import ma.projet.maisonconnectee.domain.action.Operation;

/**
 * Le catalogue des actions que l'assistant peut faire, rangées par identifiant (T9.1).
 *
 * <p>C'est un <b>registre</b> : on y enregistre des {@link OutilAgent}, puis on les appelle par
 * leur identifiant avec {@link #executer(String, Map)}. Le parseur local (T9.2) et l'agent Claude
 * (T9.3) passent tous les deux par ici : une action marche donc de la même façon, quelle que soit
 * la manière dont la phrase a été comprise. Une erreur (pièce inconnue, demande ambiguë) ne fait
 * jamais planter l'application : elle devient un {@link ResultatOutil} en échec, avec une
 * explication.
 */
public class CatalogueActions {

    private static final Logger log = LoggerFactory.getLogger(CatalogueActions.class);

    private final Map<String, OutilAgent> outils = new LinkedHashMap<>();
    private final ResolveurCibles resolveur;

    /**
     * Crée un catalogue vide.
     *
     * @param resolveur le résolveur de pièces et d'appareils partagé par les outils
     */
    public CatalogueActions(ResolveurCibles resolveur) {
        this.resolveur = Objects.requireNonNull(resolveur);
    }

    /**
     * Crée le catalogue complet de l'application.
     *
     * @param env la maison, les scénarios, l'historique, le tarif, l'horloge et l'IA
     * @return le catalogue, avec tous ses outils
     */
    public static CatalogueActions standard(EnvironnementAgent env) {
        ResolveurCibles resolveur = new ResolveurCibles(env.maison());
        CatalogueActions catalogue = new CatalogueActions(resolveur);
        for (Operation operation : Operation.values()) {
            catalogue.enregistrer(new OutilCommande(operation, resolveur));
        }
        catalogue.enregistrer(new OutilNiveau(resolveur));
        catalogue.enregistrer(new OutilTemperature(resolveur));
        catalogue.enregistrer(new OutilScenario(env.scenarios(), env.horloge()));
        catalogue.enregistrer(new OutilListeScenarios(env.scenarios()));
        catalogue.enregistrer(new OutilEtat(resolveur, env.horloge()));
        catalogue.enregistrer(new OutilCapteurs(resolveur));
        catalogue.enregistrer(new OutilConsommation(env.maison(), env.historique(), env.tarif(), env.horloge()));
        env.serviceIA().ifPresent(ia -> catalogue.enregistrer(new OutilConseils(ia, env.tarif(), env.horloge())));
        return catalogue;
    }

    /**
     * Ajoute un outil au catalogue.
     *
     * @param outil l'outil
     * @throws IllegalArgumentException si un outil a déjà cet identifiant, ou si l'identifiant
     *                                  n'est pas fait de lettres minuscules et de « _ »
     */
    public void enregistrer(OutilAgent outil) {
        String id = outil.getId();
        if (!id.matches("[a-z][a-z_]*")) {
            throw new IllegalArgumentException("Identifiant d'outil invalide : " + id);
        }
        if (outils.putIfAbsent(id, outil) != null) {
            throw new IllegalArgumentException("Un outil s'appelle déjà « " + id + " »");
        }
    }

    /**
     * Retourne les outils, dans l'ordre où ils ont été enregistrés.
     *
     * @return une vue non modifiable
     */
    public Collection<OutilAgent> getOutils() {
        return Collections.unmodifiableCollection(outils.values());
    }

    /**
     * Cherche un outil par son identifiant.
     *
     * @param id l'identifiant, par exemple {@code "allumer"}
     * @return l'outil, ou vide
     */
    public Optional<OutilAgent> trouver(String id) {
        return Optional.ofNullable(outils.get(id));
    }

    /**
     * Retourne le résolveur de pièces et d'appareils.
     *
     * @return le résolveur
     */
    public ResolveurCibles getResolveur() {
        return resolveur;
    }

    /**
     * Appelle un outil par son identifiant.
     *
     * @param id        l'identifiant de l'outil
     * @param arguments ses arguments, par nom de paramètre
     * @return le compte rendu ; en échec si l'outil n'existe pas ou n'a pas pu agir
     */
    public ResultatOutil executer(String id, Map<String, ?> arguments) {
        OutilAgent outil = outils.get(id);
        if (outil == null) {
            return ResultatOutil.echec("Je ne sais pas faire « " + id + " ».");
        }
        try {
            ResultatOutil resultat = outil.executer(new Arguments(arguments));
            log.info("Assistant : {} {} → {}", id, arguments, resultat.message().replace('\n', ' '));
            return resultat;
        } catch (ArgumentInvalideException | IllegalArgumentException | IllegalStateException e) {
            log.info("Assistant : {} {} impossible : {}", id, arguments, e.getMessage());
            return ResultatOutil.echec(e.getMessage());
        }
    }
}
