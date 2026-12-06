package ma.projet.maisonconnectee.agent.outil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;

import ma.projet.maisonconnectee.agent.Arguments;
import ma.projet.maisonconnectee.agent.ArgumentInvalideException;
import ma.projet.maisonconnectee.agent.Famille;
import ma.projet.maisonconnectee.agent.OutilAgent;
import ma.projet.maisonconnectee.agent.ParametreOutil;
import ma.projet.maisonconnectee.agent.ResolveurCibles;
import ma.projet.maisonconnectee.agent.ResultatOutil;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.action.ReglerConsigneAction;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capacite.Reglable;

/**
 * Règle la température voulue (consigne) d'un thermostat, d'un chauffage ou d'une
 * climatisation, en valeur absolue (« mets 22 degrés ») ou relative (« monte d'un degré »)
 * (T9.1).
 *
 * <p>Dans une pièce, on règle son thermostat s'il y en a un, sinon ses radiateurs et sa
 * climatisation. Un appareil éteint est allumé : régler la température d'un radiateur éteint
 * n'aurait pas d'effet.
 */
public class OutilTemperature implements OutilAgent {

    private final ResolveurCibles resolveur;

    /**
     * Crée l'outil.
     *
     * @param resolveur pour retrouver les appareils visés
     */
    public OutilTemperature(ResolveurCibles resolveur) {
        this.resolveur = resolveur;
    }

    @Override
    public String getId() {
        return "regler_temperature";
    }

    @Override
    public String getDescription() {
        return "Règle la température voulue (consigne, en °C) d'une pièce : son thermostat, sinon ses "
                + "radiateurs ou sa climatisation, qui sont allumés si besoin. Donner soit « consigne » "
                + "(valeur absolue), soit « variation » (par exemple +1 ou -2). Sans pièce : le thermostat de la maison.";
    }

    @Override
    public List<ParametreOutil> getParametres() {
        return List.of(
                ParametreOutil.nombre("consigne", "Température voulue en °C.", false, 5, 30),
                ParametreOutil.nombre("variation", "Changement de la consigne actuelle en °C (positif ou négatif).", false, -10, 10),
                ParametreOutil.texte("piece", "Nom de la pièce. Absent = le thermostat de la maison.", false),
                ParametreOutil.texte("appareil", "Nom exact d'un appareil précis.", false));
    }

    @Override
    public ResultatOutil executer(Arguments arguments) {
        OptionalDouble consigne = arguments.nombre("consigne");
        OptionalDouble variation = arguments.nombre("variation");
        if (consigne.isEmpty() && variation.isEmpty()) {
            throw new ArgumentInvalideException("Quelle température voulez-vous ?");
        }
        List<Appareil> cibles = choisirAppareils(arguments);

        List<String> comptesRendus = new ArrayList<>();
        for (Appareil appareil : cibles) {
            Reglable reglable = (Reglable) appareil;
            double avant = reglable.getValeurCible();
            double voulue = consigne.isPresent() ? consigne.getAsDouble() : avant + variation.getAsDouble();
            if (voulue < reglable.getValeurMin() || voulue > reglable.getValeurMax()) {
                throw new ArgumentInvalideException(String.format(Locale.ROOT,
                        "« %s » se règle entre %.0f et %.0f °C (demandé : %.1f °C).",
                        appareil.getNom(), reglable.getValeurMin(), reglable.getValeurMax(), voulue));
            }
            reglage((Appareil & Reglable) appareil, voulue).executer();
            String texte = String.format(Locale.ROOT, "%s réglé à %.1f °C (avant %.1f °C)", appareil.getNom(), voulue, avant);
            if (appareil instanceof Allumable allumable && !allumable.estAllume()) {
                allumable.allumer();
                texte += " et allumé";
            }
            comptesRendus.add(texte);
        }
        return ResultatOutil.action(String.join(" ; ", comptesRendus) + ".");
    }

    private List<Appareil> choisirAppareils(Arguments arguments) {
        Optional<String> piece = arguments.texte("piece");
        if (arguments.texte("appareil").isPresent()) {
            return resolveur.cibles(piece, arguments.texte("appareil"), Optional.empty(), null,
                    Reglable.class::isInstance, "régler la température de");
        }
        if (piece.isEmpty()) {
            return resolveur.cibles(Optional.empty(), Optional.empty(), Optional.of(Famille.THERMOSTAT), null,
                    Reglable.class::isInstance, "régler");
        }
        // Dans une pièce : son thermostat, sinon ses radiateurs et sa climatisation.
        List<ElementMaison> zones = resolveur.zones(piece.get());
        List<Appareil> thermostats = zones.stream().flatMap(z -> z.getAppareils().stream())
                .filter(Famille.THERMOSTAT::contient).toList();
        if (!thermostats.isEmpty()) {
            return thermostats;
        }
        return resolveur.cibles(piece, Optional.empty(), Optional.empty(), null,
                a -> a instanceof Reglable, "régler la température");
    }

    // Méthode générique : elle « capture » le type intersection Appareil & Reglable.
    private static <A extends Appareil & Reglable> ReglerConsigneAction<A> reglage(A appareil, double consigne) {
        return new ReglerConsigneAction<>(appareil, consigne);
    }
}
