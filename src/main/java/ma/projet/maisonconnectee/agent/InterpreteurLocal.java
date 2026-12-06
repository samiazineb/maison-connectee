package ma.projet.maisonconnectee.agent;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ma.projet.maisonconnectee.agent.outil.OutilCommande;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.ElementMaison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.capteur.Capteur;
import ma.projet.maisonconnectee.scenario.GestionnaireScenarios;
import ma.projet.maisonconnectee.scenario.Scenario;

/**
 * Le parseur d'intentions local : il comprend une phrase grâce à des mots-clés, sans réseau
 * (T9.2). C'est le <i>fallback</i> de l'assistant quand Claude n'est pas disponible.
 *
 * <p>Il reconnaît, dans cet ordre :
 * <ol>
 *   <li>la réponse à une question qu'il vient de poser (« Dans quelle pièce ? » → « le salon ») ;</li>
 *   <li>les salutations, l'aide, l'heure ;</li>
 *   <li>un scénario nommé (« lance le scénario cinéma ») ;</li>
 *   <li>une routine en plusieurs étapes (« prépare la maison pour la nuit », T9.5) ;</li>
 *   <li>une question (consommation, température, état de la maison, conseils) ;</li>
 *   <li>un ressenti (« il fait sombre », « j'ai froid dans la chambre enfant ») ;</li>
 *   <li>des commandes, éventuellement enchaînées (« allume le salon et ferme les volets »).</li>
 * </ol>
 *
 * <p>Il a une petite <b>mémoire</b> : la dernière pièce dont on a parlé (« allume le bureau »,
 * puis « il fait sombre ici ») et la question en attente.
 */
public class InterpreteurLocal {

    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern NOMBRE = Pattern.compile("([+-]?\\d+(?:[.,]\\d+)?)\\s*(%|pourcent|pour cent|degres?|deg|c\\b)?");
    private static final Pattern SEPARATEURS = Pattern.compile(" (?:et|puis|ensuite|apres|aussi) ");

    private static final List<String> INTERROGATIFS = List.of("quel", "quelle", "quels", "quelles", "combien",
            "est ce", "qu est ce", "comment", "pourquoi", "y a t il", "fait il");
    private static final List<String> DEMANDES_POLIES = List.of("peux tu", "pourrais tu", "tu peux", "veux tu",
            "pouvez vous", "pourriez vous", "voudrais", "j aimerais", "je veux");

    /** Les verbes d'action reconnus. */
    private enum Verbe { ALLUMER, ETEINDRE, OUVRIR, FERMER, VERROUILLER, DEVERROUILLER, REGLER, AUGMENTER, DIMINUER }

    private final ResolveurCibles resolveur;
    private final GestionnaireScenarios scenarios;
    private final Supplier<LocalDateTime> horloge;

    private String pieceCourante;
    private Intention enAttente;

    /**
     * Crée le parseur.
     *
     * @param resolveur pour retrouver pièces et appareils
     * @param scenarios pour reconnaître les noms de scénarios
     * @param horloge   l'heure simulée
     */
    public InterpreteurLocal(ResolveurCibles resolveur, GestionnaireScenarios scenarios, Supplier<LocalDateTime> horloge) {
        this.resolveur = Objects.requireNonNull(resolveur);
        this.scenarios = Objects.requireNonNull(scenarios);
        this.horloge = Objects.requireNonNull(horloge);
    }

    /**
     * Comprend une phrase.
     *
     * @param phrase la phrase de l'utilisateur
     * @return ce qui a été compris
     */
    public Comprehension comprendre(String phrase) {
        String n = Texte.normaliser(phrase);
        List<String> mots = Texte.mots(n);
        if (mots.isEmpty()) {
            return new Comprehension.Incompris("Je n'ai rien reçu. " + exemples());
        }
        boolean question = (phrase.contains("?") || INTERROGATIFS.stream().anyMatch(i -> n.startsWith(i + " ")))
                && DEMANDES_POLIES.stream().noneMatch(p -> Texte.contientExpression(n, p));

        Intention attente = enAttente;
        enAttente = null;
        if (attente != null && verbe(mots).isEmpty()) {
            Optional<Comprehension> suite = completer(attente, n);
            if (suite.isPresent()) {
                return suite.get();
            }
        }

        Optional<Comprehension> simple = politesse(n, mots);
        if (simple.isPresent()) {
            return simple.get();
        }
        Optional<Comprehension> scenario = scenario(n, mots, question);
        if (scenario.isPresent()) {
            return scenario.get();
        }
        Optional<Routine> routine = Routine.reconnaitre(n);
        if (routine.isPresent() && !question) {
            Routine r = routine.get();
            return new Comprehension.Plan(r.getAnnonce(),
                    r.planifier(resolveur.getMaison(), resolveur, horloge.get().toLocalTime()),
                    r.remarques(resolveur.getMaison()));
        }
        Optional<Comprehension> information = information(n, mots, question);
        if (information.isPresent()) {
            return information.get();
        }
        Optional<Comprehension> ressenti = ressenti(n, mots);
        if (ressenti.isPresent()) {
            return ressenti.get();
        }
        Optional<Comprehension> commandes = commandes(n);
        return commandes.orElseGet(() -> new Comprehension.Incompris("Je n'ai pas compris « " + phrase.strip() + " ». " + exemples()));
    }

    /**
     * Retourne la dernière pièce dont on a parlé.
     *
     * @return son nom, ou vide
     */
    public Optional<String> getPieceCourante() {
        return Optional.ofNullable(pieceCourante);
    }

    /**
     * Note la pièce dont on parle (appelé aussi après une action réussie).
     *
     * @param piece le nom de la pièce
     */
    public void setPieceCourante(String piece) {
        this.pieceCourante = piece;
    }

    /** Oublie la mémoire de la conversation. */
    public void oublier() {
        pieceCourante = null;
        enAttente = null;
    }

    // ----- 1. Réponse à une question en attente -----

    private Optional<Comprehension> completer(Intention attente, String n) {
        if (resolveur.designeLaMaison(n)) {
            return Optional.of(plan(List.of(attente)));
        }
        List<Piece> pieces = resolveur.piecesCitees(n);
        if (pieces.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(avecPieces(attente, n));
    }

    // ----- 2. Politesse, aide, heure -----

    private Optional<Comprehension> politesse(String n, List<String> mots) {
        Set<String> salutations = Set.of("bonjour", "salut", "hello", "coucou", "bonsoir", "hey", "slt");
        if (mots.size() <= 3 && mots.stream().anyMatch(salutations::contains)
                && mots.stream().allMatch(m -> salutations.contains(m) || m.equals("maison") || m.length() <= 2)) {
            return Optional.of(new Comprehension.Reponse("Bonjour ! Je suis l'assistant de la maison. " + exemples()));
        }
        if (mots.contains("merci") && mots.size() <= 5) {
            return Optional.of(new Comprehension.Reponse("Avec plaisir !"));
        }
        if (mots.contains("aide") || Texte.contientExpression(n, "que sais tu faire")
                || Texte.contientExpression(n, "tu sais faire quoi") || Texte.contientExpression(n, "que peux tu faire")) {
            return Optional.of(new Comprehension.Reponse(aide()));
        }
        if (Texte.contientExpression(n, "quelle heure")) {
            return Optional.of(new Comprehension.Reponse("Il est " + horloge.get().format(FORMAT_HEURE) + " (heure simulée)."));
        }
        return Optional.empty();
    }

    // ----- 3. Scénarios -----

    private Optional<Comprehension> scenario(String n, List<String> mots, boolean question) {
        boolean parleDeScenario = mots.stream().anyMatch(m -> m.startsWith("scenario"));
        if (parleDeScenario && (question || mots.stream().anyMatch(m -> Set.of("liste", "lister", "quels", "montre",
                "disponibles", "existe", "existent").contains(m)))) {
            return Optional.of(plan(List.of(Intention.de("lister_scenarios"))));
        }
        boolean verbeLancer = mots.stream().anyMatch(m -> m.startsWith("lanc") || m.startsWith("activ")
                || m.startsWith("demarr") || m.equals("mode") || m.startsWith("declench") || m.startsWith("execut"));
        for (Scenario s : scenarios.getScenarios()) {
            List<String> motsNom = Texte.motsUtiles(s.getNom());
            boolean complet = !motsNom.isEmpty() && motsNom.stream().allMatch(m -> Texte.contientMot(mots, m));
            boolean partiel = motsNom.stream().anyMatch(m -> Texte.contientMot(mots, m));
            boolean seul = Texte.normaliser(s.getNom()).equals(n);
            if (seul && !Texte.normaliser(s.getNom()).equals("bonjour")
                    || complet && (verbeLancer || parleDeScenario) || partiel && parleDeScenario) {
                return Optional.of(plan(List.of(Intention.de("activer_scenario").avec("nom", s.getNom()))));
            }
        }
        if (parleDeScenario && verbeLancer) {
            return Optional.of(new Comprehension.Reponse("Quel scénario ? Je connais : "
                    + ResolveurCibles.noms(scenarios.getScenarios().stream().map(Scenario::getNom).toList()) + "."));
        }
        return Optional.empty();
    }

    // ----- 5. Questions -----

    private Optional<Comprehension> information(String n, List<String> mots, boolean question) {
        if (mots.stream().anyMatch(m -> m.startsWith("conseil") || m.startsWith("econom") || m.startsWith("astuce"))) {
            return Optional.of(plan(List.of(Intention.de("conseils_economie"))));
        }
        if (mots.stream().anyMatch(m -> m.startsWith("consomm") || m.equals("conso") || m.startsWith("cout")
                || m.equals("coute") || m.startsWith("factur") || m.equals("kwh") || m.startsWith("depens")
                || m.startsWith("energie") || m.startsWith("electricite"))) {
            return Optional.of(plan(List.of(Intention.de("consommation").avec("periode", periode(n)))));
        }
        boolean sansVerbe = verbe(mots).isEmpty();
        String grandeur = null;
        if (mots.stream().anyMatch(m -> m.startsWith("temperature") || m.equals("degres")) && (question || sansVerbe)) {
            grandeur = "temperature";
        } else if (mots.stream().anyMatch(m -> m.startsWith("humidite"))) {
            grandeur = "humidite";
        } else if (mots.stream().anyMatch(m -> m.startsWith("luminosite"))) {
            grandeur = "luminosite";
        } else if (question && (mots.contains("mouvement") || Texte.contientExpression(n, "quelqu un") || mots.contains("presence"))) {
            grandeur = "mouvement";
        } else if (question && mots.stream().anyMatch(m -> m.startsWith("fenetre"))) {
            grandeur = "ouverture";
        } else if (mots.contains("fumee") || mots.contains("incendie") || mots.contains("feu")) {
            grandeur = "fumee";
        }
        if (grandeur != null) {
            String g = grandeur;
            return Optional.of(plan(parPiece(n, Intention.de("lire_capteurs").avec("grandeur", g))));
        }
        if (mots.contains("etat") || mots.contains("resume") || mots.contains("bilan")
                || question && mots.stream().anyMatch(m -> m.startsWith("allum") || m.equals("marche")
                || m.startsWith("ouvert") || m.startsWith("ferme") || m.startsWith("verrouill") || m.equals("tourne"))) {
            return Optional.of(plan(parPiece(n, Intention.de("etat_maison"))));
        }
        return Optional.empty();
    }

    // Une intention par pièce citée (questions : « chambre » interroge les deux chambres).
    private List<Intention> parPiece(String n, Intention intention) {
        List<Piece> pieces = resolveur.piecesCitees(n);
        if (pieces.isEmpty()) {
            return List.of(intention);
        }
        retenir(pieces);
        return pieces.stream().map(p -> intention.avec("piece", p.getNom())).toList();
    }

    private static String periode(String n) {
        if (Texte.contientExpression(n, "derniere heure") || Texte.contientExpression(n, "cette heure")) {
            return "derniere_heure";
        }
        if (n.contains("24") || Texte.contientExpression(n, "hier")) {
            return "dernieres_24h";
        }
        if (n.contains("semaine") || n.contains("7 jours") || n.contains("sept jours")) {
            return "sept_jours";
        }
        if (Texte.contientExpression(n, "depuis le debut") || Texte.contientExpression(n, "en tout")
                || Texte.contientExpression(n, "au total") || Texte.contientExpression(n, "total")) {
            return "tout";
        }
        return "aujourdhui";
    }

    // ----- 6. Ressentis : « il fait sombre », « j'ai froid »... -----

    private Optional<Comprehension> ressenti(String n, List<String> mots) {
        if (contientUne(n, "sombre", "fait noir", "voit rien", "voit pas", "pas assez de lumiere", "manque de lumiere")) {
            return Optional.of(versPiece(n, Intention.de("allumer").avec("famille", Famille.LUMIERE.getId()), true));
        }
        if (contientUne(n, "trop clair", "trop de lumiere", "trop lumineux", "eblouit", "trop de soleil")) {
            return Optional.of(versPiece(n, Intention.de("fermer"), false));
        }
        if (contientUne(n, "froid", "gele", "caille", "glacial", "frais")) {
            return Optional.of(versPiece(n, Intention.de("regler_temperature").avec("variation", 2), false));
        }
        if (contientUne(n, "chaud", "etouffe", "canicule", "transpire", "chaleur")) {
            List<ElementMaison> zones = zonesSansQuestion(n);
            if (zones.isEmpty()) {
                return Optional.of(plan(List.of(Intention.de("allumer").avec("famille", Famille.CLIMATISATION.getId()))));
            }
            List<Intention> plan = new ArrayList<>();
            for (ElementMaison zone : zones) {
                Intention intention;
                if (zone.getAppareils().stream().anyMatch(Famille.CLIMATISATION::contient)) {
                    intention = Intention.de("allumer").avec("famille", Famille.CLIMATISATION.getId());
                } else if (zone.getAppareils().stream().anyMatch(Famille.VENTILATION::contient)) {
                    intention = Intention.de("allumer").avec("famille", Famille.VENTILATION.getId());
                } else {
                    intention = Intention.de("regler_temperature").avec("variation", -2);
                }
                plan.add(intention.avec("piece", zone.getNom()));
            }
            return Optional.of(plan(plan));
        }
        if (contientUne(n, "humide", "buee", "humidite")) {
            return Optional.of(versPiece(n, Intention.de("allumer").avec("famille", Famille.VENTILATION.getId()), false));
        }
        return Optional.empty();
    }

    // Les pièces citées, ou la pièce courante (« ici »), sans jamais poser de question.
    private List<ElementMaison> zonesSansQuestion(String n) {
        try {
            if (!resolveur.piecesCitees(n).isEmpty()) {
                List<ElementMaison> zones = resolveur.zones(n);
                retenirZones(zones);
                return zones;
            }
        } catch (ArgumentInvalideException e) {
            return List.copyOf(resolveur.piecesCitees(n));
        }
        return pieceCourante == null ? List.of() : resolveur.zones(pieceCourante);
    }

    // Applique une intention à la pièce citée, sinon à la pièce courante, sinon demande (si besoin).
    private Comprehension versPiece(String n, Intention intention, boolean demanderSiInconnue) {
        if (!resolveur.piecesCitees(n).isEmpty() || resolveur.designeLaMaison(n)) {
            return avecPieces(intention, n);
        }
        if (pieceCourante != null) {
            return plan(List.of(intention.avec("piece", pieceCourante)));
        }
        if (demanderSiInconnue) {
            return question("Dans quelle pièce ?", intention);
        }
        return plan(List.of(intention));
    }

    // ----- 7. Commandes -----

    private Optional<Comprehension> commandes(String n) {
        List<Intention> intentions = new ArrayList<>();
        Verbe precedent = null;
        for (String clause : SEPARATEURS.split(n)) {
            List<String> mots = Texte.mots(clause);
            Optional<Verbe> verbe = verbe(mots);
            if (verbe.isEmpty() && precedent == null) {
                continue;
            }
            Verbe v = verbe.orElse(precedent);
            precedent = v;
            Comprehension resultat = commande(v, clause, mots);
            if (resultat instanceof Comprehension.Plan p) {
                intentions.addAll(p.intentions());
            } else {
                return Optional.of(resultat); // une question à poser : on s'arrête là
            }
        }
        return intentions.isEmpty() ? Optional.empty() : Optional.of(plan(intentions));
    }

    private Comprehension commande(Verbe verbe, String clause, List<String> mots) {
        Set<Famille> familles = Famille.citees(mots);
        boolean porte = familles.contains(Famille.SERRURE);
        boolean temperature = mots.stream().anyMatch(m -> m.startsWith("temperature") || m.startsWith("degre"))
                || familles.contains(Famille.THERMOSTAT)
                || (verbe == Verbe.AUGMENTER || verbe == Verbe.DIMINUER || verbe == Verbe.REGLER)
                && (familles.contains(Famille.CHAUFFAGE) || familles.contains(Famille.CLIMATISATION));
        Matcher nombre = NOMBRE.matcher(clause);
        OptionalDouble valeur = OptionalDouble.empty();
        String unite = "";
        if (nombre.find()) {
            valeur = OptionalDouble.of(Double.parseDouble(nombre.group(1).replace(',', '.')));
            unite = nombre.group(2) == null ? "" : nombre.group(2);
        }
        boolean pourcent = unite.startsWith("%") || unite.startsWith("pour");
        temperature = temperature || unite.startsWith("deg") || unite.equals("c");

        Intention base;
        switch (verbe) {
            case ALLUMER, ETEINDRE -> {
                base = Intention.de(verbe == Verbe.ALLUMER ? "allumer" : "eteindre");
                if (familles.isEmpty() && (mots.contains("tout") || mots.contains("tous") || mots.contains("toutes"))) {
                    base = base.avec("famille", OutilCommande.TOUT);
                }
            }
            case OUVRIR -> base = Intention.de(porte ? "deverrouiller" : "ouvrir");
            case FERMER -> base = Intention.de(porte ? "verrouiller" : "fermer");
            case VERROUILLER -> base = Intention.de("verrouiller");
            case DEVERROUILLER -> base = Intention.de("deverrouiller");
            case REGLER -> {
                if (valeur.isEmpty()) {
                    return commande(Verbe.ALLUMER, clause, mots); // « mets le chauffage »
                }
                double v = valeur.getAsDouble();
                base = temperature || !pourcent && v >= 5 && v <= 30 && !familles.contains(Famille.LUMIERE)
                        && !familles.contains(Famille.VOLET) && !familles.contains(Famille.VENTILATION)
                        ? Intention.de("regler_temperature").avec("consigne", v)
                        : Intention.de("regler_niveau").avec("niveau", v);
            }
            case AUGMENTER, DIMINUER -> {
                int signe = verbe == Verbe.AUGMENTER ? 1 : -1;
                if (temperature) {
                    base = Intention.de("regler_temperature").avec("variation", signe * Math.abs(valeur.orElse(1)));
                } else if (familles.contains(Famille.VOLET) && !pourcent) {
                    base = Intention.de(signe > 0 ? "ouvrir" : "fermer");
                } else {
                    double niveau = pourcent ? valeur.getAsDouble() : (signe > 0 ? 100 : 30);
                    base = Intention.de("regler_niveau").avec("niveau", niveau);
                }
            }
            default -> throw new IllegalStateException();
        }
        Intention commande = base;

        // Familles citées (sauf la porte, déjà traduite en verrouiller / déverrouiller). Pour une
        // température, c'est l'outil qui choisit thermostat, radiateurs ou clim.
        List<Famille> visees = commande.outil().equals("regler_temperature") ? List.of()
                : familles.stream().filter(f -> f != Famille.SERRURE && f != Famille.THERMOSTAT).toList();

        // Un appareil précis nommé (« la lampe de chevet ») passe avant tout le reste.
        List<Appareil> nommes = resolveur.appareilsNommes(clause).stream().filter(a -> !(a instanceof Capteur<?>)).toList();
        if (!nommes.isEmpty()) {
            nommes.stream().flatMap(a -> a.getPiece().stream()).findFirst().ifPresent(p -> pieceCourante = p.getNom());
            return plan(nommes.stream().map(a -> commande.avec("appareil", a.getNom())).toList());
        }
        List<Intention> parFamille = visees.isEmpty() ? List.of(commande)
                : visees.stream().map(f -> commande.avec("famille", f.getId())).toList();

        boolean toutLaMaison = resolveur.designeLaMaison(clause) || Texte.contientExpression(clause, "partout");
        if (!resolveur.piecesCitees(clause).isEmpty() && !toutLaMaison) {
            List<Intention> resultat = new ArrayList<>();
            for (Intention intention : parFamille) {
                Comprehension c = avecPieces(intention, clause);
                if (!(c instanceof Comprehension.Plan p)) {
                    return c;
                }
                resultat.addAll(p.intentions());
            }
            return plan(resultat);
        }
        if (toutLaMaison) {
            return plan(parFamille);
        }
        // Pas de pièce citée : « ici » = la dernière pièce dont on a parlé ; sinon, on demande
        // seulement si la commande vise des appareils de plusieurs pièces.
        List<Intention> resultat = new ArrayList<>();
        for (Intention intention : parFamille) {
            if (Texte.contientExpression(clause, "ici") && pieceCourante != null || ambigu(intention) && pieceCourante != null) {
                resultat.add(intention.avec("piece", pieceCourante));
            } else if (ambigu(intention)) {
                return question("Dans quelle pièce ?", intention);
            } else {
                resultat.add(intention);
            }
        }
        return plan(resultat);
    }

    // La commande, sans pièce, viserait des appareils de plusieurs pièces (lumières, radiateurs...).
    private boolean ambigu(Intention intention) {
        // Volets, porte, alarme, température : toute la maison convient.
        if (!Set.of("allumer", "eteindre", "regler_niveau").contains(intention.outil())) {
            return false;
        }
        Object famille = intention.arguments().get("famille");
        if (OutilCommande.TOUT.equals(famille)) {
            return false;
        }
        Famille voulue = famille == null ? Famille.LUMIERE : Famille.parId(String.valueOf(famille)).orElse(Famille.LUMIERE);
        long pieces = resolveur.getMaison().getPieces().stream()
                .filter(p -> p.getAppareils().stream().anyMatch(voulue::contient))
                .count();
        return pieces > 1;
    }

    // ----- Outils communs -----

    // Complète une intention avec les pièces citées ; pose une question si c'est ambigu.
    private Comprehension avecPieces(Intention intention, String texte) {
        try {
            List<ElementMaison> zones = resolveur.zones(texte);
            retenirZones(zones);
            if (zones.size() == 1 && zones.get(0) == resolveur.getMaison()) {
                return plan(List.of(intention));
            }
            return plan(zones.stream().map(z -> intention.avec("piece", z.getNom())).toList());
        } catch (ArgumentInvalideException e) {
            List<String> possibles = resolveur.piecesCitees(texte).stream().map(Piece::getNom).toList();
            String texteQuestion = possibles.size() > 1
                    ? "Laquelle : " + String.join(" ou ", possibles) + " ?"
                    : e.getMessage();
            return question(texteQuestion, intention);
        }
    }

    private Comprehension question(String texte, Intention intention) {
        enAttente = intention;
        return new Comprehension.Question(texte, intention);
    }

    private static Comprehension.Plan plan(List<Intention> intentions) {
        return new Comprehension.Plan("", intentions, List.of());
    }

    private void retenir(List<Piece> pieces) {
        if (pieces.size() == 1) {
            pieceCourante = pieces.get(0).getNom();
        }
    }

    private void retenirZones(List<ElementMaison> zones) {
        if (zones.size() == 1 && zones.get(0) instanceof Piece piece) {
            pieceCourante = piece.getNom();
        }
    }

    private static boolean contientUne(String n, String... expressions) {
        for (String expression : expressions) {
            if (Texte.contientExpression(n, expression)) {
                return true;
            }
        }
        return false;
    }

    private static Optional<Verbe> verbe(List<String> mots) {
        for (String m : mots) {
            Verbe v = verbeDe(m);
            if (v != null) {
                return Optional.of(v);
            }
        }
        return Optional.empty();
    }

    private static Verbe verbeDe(String m) {
        if (m.startsWith("deverrouill") || m.startsWith("debloqu")) {
            return Verbe.DEVERROUILLER;
        }
        if (m.startsWith("verrouill") || m.equals("boucle")) {
            return Verbe.VERROUILLER;
        }
        if (m.startsWith("allum") || m.startsWith("rallum") || m.startsWith("demarr") || m.startsWith("branch")
                || m.equals("active") || m.equals("activer") || m.equals("activez") || m.equals("lance") || m.equals("lancer")) {
            return Verbe.ALLUMER;
        }
        if (m.startsWith("etein") || m.equals("eteint") || m.startsWith("coup") || m.startsWith("arret")
                || m.startsWith("desactiv") || m.startsWith("stopp") || m.equals("stop")) {
            return Verbe.ETEINDRE;
        }
        if (m.startsWith("ouvr") || m.equals("remonte") || m.equals("remonter")) {
            return Verbe.OUVRIR;
        }
        if (m.equals("ferme") || m.equals("fermer") || m.equals("fermez") || m.equals("fermes")
                || m.startsWith("descend")) {
            return Verbe.FERMER;
        }
        if (m.startsWith("augment") || m.equals("monte") || m.equals("monter") || m.equals("montez")
                || m.startsWith("rechauff")) {
            return Verbe.AUGMENTER;
        }
        if (m.startsWith("baiss") || m.startsWith("diminu") || m.startsWith("tamis") || m.startsWith("redui")
                || m.startsWith("refroidi")) {
            return Verbe.DIMINUER;
        }
        if (m.startsWith("regl") || m.equals("mets") || m.equals("met") || m.equals("mettre") || m.equals("mettez")
                || m.equals("passe") || m.equals("fixe") || m.equals("programme")) {
            return Verbe.REGLER;
        }
        return null;
    }

    private static String exemples() {
        return "Essayez : « allume le salon », « il fait sombre dans le bureau », « mets 22 degrés dans le salon », "
                + "« prépare la maison pour la nuit » ou « combien j'ai consommé aujourd'hui ? ».";
    }

    private static String aide() {
        return """
                Je peux :
                • allumer, éteindre, ouvrir ou fermer : « allume la lampe de chevet », « ferme les volets des chambres » ;
                • régler : « mets 22 degrés dans le salon », « baisse la lumière du salon à 30 % » ;
                • comprendre un ressenti : « il fait sombre ici », « j'ai froid dans la chambre enfant » ;
                • enchaîner : « éteins le bureau et allume le couloir » ;
                • préparer la maison : « bonne nuit », « je pars », « je rentre », « je me lève » ;
                • lancer un scénario : « lance le scénario cinéma » ;
                • répondre : « quelle température dans la cuisine ? », « qu'est-ce qui est allumé ? », \
                « combien j'ai consommé cette semaine ? », « des conseils pour économiser ? ».""";
    }
}
