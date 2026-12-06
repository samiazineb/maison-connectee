package ma.projet.maisonconnectee.ia;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import ma.projet.maisonconnectee.consommation.BilanCout;
import ma.projet.maisonconnectee.consommation.Enregistrement;
import ma.projet.maisonconnectee.consommation.HistoriqueConsommation;
import ma.projet.maisonconnectee.consommation.Tarif;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.Maison;
import ma.projet.maisonconnectee.domain.Piece;
import ma.projet.maisonconnectee.domain.actionneur.Volet;
import ma.projet.maisonconnectee.ia.ProfilConsommation.CoutTarif;
import ma.projet.maisonconnectee.ia.ProfilConsommation.EtatPiece;
import ma.projet.maisonconnectee.ia.ProfilConsommation.UsageAppareil;
import ma.projet.maisonconnectee.ia.anomalie.DetecteurIQR;
import ma.projet.maisonconnectee.ia.anomalie.DetecteurScoreZ;
import ma.projet.maisonconnectee.ia.conseil.RecommandeurHeuristique;
import ma.projet.maisonconnectee.ia.habitude.JournalActivite;
import ma.projet.maisonconnectee.ia.habitude.Observation;
import ma.projet.maisonconnectee.ia.habitude.SuggesteurRegles;
import ma.projet.maisonconnectee.ia.habitude.SuggestionRegle;
import ma.projet.maisonconnectee.ia.habitude.Usages;
import ma.projet.maisonconnectee.ia.prediction.Evaluateur;
import ma.projet.maisonconnectee.ia.prediction.Metriques;
import ma.projet.maisonconnectee.ia.prediction.PredicteurAutomatique;
import ma.projet.maisonconnectee.ia.prediction.PredicteurMoyenneMobile;
import ma.projet.maisonconnectee.ia.prediction.PredicteurNaif;
import ma.projet.maisonconnectee.ia.prediction.PredicteurRegression;
import ma.projet.maisonconnectee.regle.MoteurRegles;

/**
 * Le point d'entrée unique de l'IA analytique (phase 8), utilisé par l'écran « Analyses IA ».
 *
 * <p>Pattern <b>Façade</b> : l'écran demande « la prévision de demain », « les anomalies », « les
 * conseils », « les règles à suggérer », sans connaître l'historique, le journal ni les modèles.
 * C'est ici qu'on prépare les données (séries horaires, profil de consommation) puis qu'on les
 * confie au modèle choisi.
 *
 * <p>Les trois modèles sont des <b>stratégies</b> (T8.1) qu'on peut changer à tout moment, y
 * compris par une implémentation distante : {@link #setPredicteur}, {@link #setDetecteur},
 * {@link #setRecommandeur}. Les méthodes d'analyse reçoivent l'instant à analyser (en général
 * le dernier battement de l'horloge), ce qui les rend faciles à tester.
 */
public class ServiceIA {

    /** Profondeur d'historique donnée aux modèles de prédiction et de détection. */
    public static final Duration PROFONDEUR = Duration.ofDays(14);
    /** Période sur laquelle on cherche des anomalies et on calcule les conseils. */
    public static final Duration PERIODE_RECENTE = Duration.ofDays(7);
    /** Taille du pic ajouté pour vérifier la détection, en kWh. */
    public static final double PIC_DE_VERIFICATION_KWH = 3.0;

    private static final Duration HEURE = Duration.ofHours(1);
    private static final int HEURES_TESTEES = 24;
    private static final double SURPLUS_MINIMAL_CAUSE = 0.1;
    private static final int CAUSES_MAX = 3;

    private final Maison maison;
    private final HistoriqueConsommation historique;
    private final JournalActivite journal;
    private final MoteurRegles regles;
    private final List<Tarif> tarifs;
    private final List<Predicteur> predicteurs;
    private final List<DetecteurAnomalie> detecteurs;
    private final SuggesteurRegles suggesteur = new SuggesteurRegles();
    private volatile Predicteur predicteur;
    private volatile DetecteurAnomalie detecteur;
    private volatile Recommandeur recommandeur = new RecommandeurHeuristique();

    /**
     * La prévision de la consommation de demain (T8.4).
     *
     * @param modele        le modèle choisi
     * @param modeleUtilise le modèle qui a vraiment calculé (le meilleur, si le modèle choisi est automatique)
     * @param historique    la consommation réelle, heure par heure
     * @param prevision     la consommation prévue, heure par heure, jusqu'à la fin de demain
     * @param jour          le jour prédit (demain)
     * @param energie       l'énergie prévue pour ce jour, en kWh
     * @param cout          son coût avec le tarif choisi, en MAD
     * @param erreur        l'erreur du modèle utilisé sur la dernière journée connue, ou {@code null}
     *                      s'il n'y a pas encore assez d'historique pour la mesurer
     * @param pourquoiPasErreur pourquoi l'erreur manque (vide si elle est là)
     * @param heuresCorrigees le nombre d'heures anormales remplacées par leur valeur habituelle
     *                      avant l'apprentissage
     */
    public record Prevision(Predicteur modele, Predicteur modeleUtilise, SerieTemporelle historique,
                            SerieTemporelle prevision, LocalDate jour, double energie, double cout,
                            Metriques erreur, String pourquoiPasErreur, int heuresCorrigees) {
    }

    // La série donnée aux modèles, et le nombre d'heures anormales qui y ont été corrigées.
    private record SerieNettoyee(SerieTemporelle serie, int corrigees) {
    }

    /**
     * La précision d'un modèle sur la dernière journée connue.
     *
     * @param modele    le modèle testé
     * @param metriques ses erreurs, ou {@code null} s'il n'a pas pu être testé
     * @param probleme  pourquoi il n'a pas pu l'être (vide sinon)
     */
    public record ComparaisonModele(Predicteur modele, Metriques metriques, String probleme) {
    }

    /**
     * Un appareil qui explique une anomalie.
     *
     * @param appareil   son nom
     * @param surplusKwh ce qu'il a consommé de plus que d'habitude, en kWh
     */
    public record Cause(String appareil, double surplusKwh) {
    }

    /**
     * Un épisode anormal : une ou plusieurs heures anormales qui se suivent (T8.3).
     *
     * @param heures les heures anormales, dans l'ordre
     * @param causes les appareils qui ont le plus consommé en plus, du plus au moins gourmand
     */
    public record Episode(List<Anomalie> heures, List<Cause> causes) {

        /**
         * Copie les listes.
         *
         * @throws IllegalArgumentException si l'épisode n'a aucune heure
         */
        public Episode {
            heures = List.copyOf(heures);
            causes = List.copyOf(causes);
            if (heures.isEmpty()) {
                throw new IllegalArgumentException("Un épisode a au moins une heure");
            }
        }

        /**
         * Retourne le début de l'épisode.
         *
         * @return le début de la première heure anormale
         */
        public LocalDateTime debut() {
            return heures.get(0).instant();
        }

        /**
         * Retourne la fin de l'épisode.
         *
         * @return la fin de la dernière heure anormale
         */
        public LocalDateTime fin() {
            return heures.get(heures.size() - 1).fin();
        }

        /**
         * Retourne l'énergie consommée pendant l'épisode.
         *
         * @return l'énergie en kWh
         */
        public double energie() {
            return heures.stream().mapToDouble(Anomalie::valeur).sum();
        }

        /**
         * Retourne l'énergie habituelle sur les mêmes heures.
         *
         * @return l'énergie en kWh
         */
        public double normale() {
            return heures.stream().mapToDouble(Anomalie::valeurNormale).sum();
        }

        /**
         * Retourne l'heure la plus anormale de l'épisode.
         *
         * @return l'anomalie au plus grand score
         */
        public Anomalie plusForte() {
            return heures.stream().max(Comparator.comparingDouble(Anomalie::score)).orElseThrow();
        }
    }

    /**
     * Le résultat de la vérification du détecteur avec un pic simulé.
     *
     * @param instant      l'heure où le pic a été ajouté
     * @param valeurAvant  la consommation réelle de cette heure
     * @param valeurAvecPic la consommation avec le pic
     * @param anomalie     l'anomalie trouvée à cette heure, ou {@code null} si le pic n'a pas été signalé
     */
    public record VerificationDetection(LocalDateTime instant, double valeurAvant, double valeurAvecPic,
                                        Anomalie anomalie) {

        /**
         * Indique si le pic a été signalé.
         *
         * @return {@code true} si le détecteur l'a trouvé
         */
        public boolean signale() {
            return anomalie != null;
        }
    }

    /**
     * Crée le service avec les modèles locaux de l'application.
     *
     * @param maison     la maison
     * @param historique l'historique de consommation (phase 7)
     * @param journal    le journal des habitudes
     * @param regles     le moteur de règles, pour ne pas suggérer une règle qui existe déjà
     * @param tarifs     les tarifs proposés, pour comparer leurs coûts
     */
    public ServiceIA(Maison maison, HistoriqueConsommation historique, JournalActivite journal,
                     MoteurRegles regles, List<Tarif> tarifs) {
        this.maison = Objects.requireNonNull(maison);
        this.historique = Objects.requireNonNull(historique);
        this.journal = Objects.requireNonNull(journal);
        this.regles = Objects.requireNonNull(regles);
        this.tarifs = List.copyOf(tarifs);
        PredicteurMoyenneMobile moyenne = new PredicteurMoyenneMobile(7);
        PredicteurNaif naif = new PredicteurNaif();
        PredicteurRegression regression = new PredicteurRegression();
        this.predicteurs = List.of(new PredicteurAutomatique(List.of(moyenne, naif, regression)), moyenne, naif, regression);
        this.detecteurs = List.of(new DetecteurScoreZ(), new DetecteurIQR());
        this.predicteur = predicteurs.get(0);
        this.detecteur = detecteurs.get(0);
    }

    // ----- Les stratégies (T8.1) -----

    /**
     * Retourne les modèles de prédiction proposés : automatique, moyenne mobile, naïf, régression.
     *
     * @return une liste non modifiable
     */
    public List<Predicteur> getPredicteurs() {
        return predicteurs;
    }

    /**
     * Retourne les détecteurs d'anomalies proposés : score-Z et IQR.
     *
     * @return une liste non modifiable
     */
    public List<DetecteurAnomalie> getDetecteurs() {
        return detecteurs;
    }

    /**
     * Retourne le modèle de prédiction utilisé.
     *
     * @return le prédicteur
     */
    public Predicteur getPredicteur() {
        return predicteur;
    }

    /**
     * Change de modèle de prédiction : n'importe quelle implémentation, locale ou distante.
     *
     * @param predicteur le nouveau modèle
     */
    public void setPredicteur(Predicteur predicteur) {
        this.predicteur = Objects.requireNonNull(predicteur);
    }

    /**
     * Retourne le détecteur d'anomalies utilisé.
     *
     * @return le détecteur
     */
    public DetecteurAnomalie getDetecteur() {
        return detecteur;
    }

    /**
     * Change de détecteur d'anomalies.
     *
     * @param detecteur le nouveau détecteur
     */
    public void setDetecteur(DetecteurAnomalie detecteur) {
        this.detecteur = Objects.requireNonNull(detecteur);
    }

    /**
     * Retourne le recommandeur utilisé.
     *
     * @return le recommandeur
     */
    public Recommandeur getRecommandeur() {
        return recommandeur;
    }

    /**
     * Change de recommandeur.
     *
     * @param recommandeur le nouveau recommandeur
     */
    public void setRecommandeur(Recommandeur recommandeur) {
        this.recommandeur = Objects.requireNonNull(recommandeur);
    }

    /**
     * Retourne le journal des habitudes.
     *
     * @return le journal
     */
    public JournalActivite getJournal() {
        return journal;
    }

    // ----- Données -----

    /**
     * Construit la série de la consommation de la maison, heure par heure, sur les heures
     * <b>complètes</b> qui précèdent un instant (l'heure en cours n'est pas finie : elle n'y est pas).
     *
     * @param maintenant l'instant de l'analyse
     * @param profondeur jusqu'où remonter dans le passé
     * @return la série (kWh par heure), vide s'il n'y a encore aucune heure complète
     */
    public SerieTemporelle serieHoraire(LocalDateTime maintenant, Duration profondeur) {
        LocalDateTime fin = maintenant.truncatedTo(ChronoUnit.HOURS);
        LocalDateTime origine = historique.getOrigine();
        LocalDateTime premiere = origine.truncatedTo(ChronoUnit.HOURS);
        if (premiere.isBefore(origine)) {
            premiere = premiere.plusHours(1); // la première heure entamée n'est pas complète
        }
        LocalDateTime debut = fin.minus(profondeur).isAfter(premiere) ? fin.minus(profondeur) : premiere;
        if (!debut.isBefore(fin)) {
            return SerieTemporelle.vide(HEURE);
        }
        // Sur une heure complète, la puissance moyenne en kW vaut l'énergie en kWh.
        NavigableMap<LocalDateTime, Double> courbe = historique.courbe(debut, fin, HEURE);
        return SerieTemporelle.depuis(courbe, HEURE);
    }

    // ----- T8.4 : prédiction -----

    /**
     * Prédit la consommation de demain, heure par heure, et mesure l'erreur du modèle.
     *
     * <p>Les heures que le détecteur juge anormales sont d'abord remplacées par leur valeur
     * habituelle : un accident (trois radiateurs oubliés une heure) ne se reproduit pas forcément le
     * lendemain, et un modèle qui recopie les jours passés le prédirait à nouveau. L'erreur est
     * celle du modèle utilisé, mesurée sur la dernière journée de cette série nettoyée.
     *
     * @param maintenant l'instant de l'analyse
     * @param tarif      le tarif, pour chiffrer le coût prévu
     * @return la prévision
     * @throws AnalyseImpossibleException s'il n'y a pas encore assez d'historique
     */
    public Prevision prevoir(LocalDateTime maintenant, Tarif tarif) {
        Predicteur modele = predicteur;
        SerieTemporelle reelle = serieHoraire(maintenant, PROFONDEUR);
        SerieNettoyee apprentissage = sansAnomalies(reelle);
        SerieTemporelle serie = apprentissage.serie();
        LocalDate demain = maintenant.toLocalDate().plusDays(1);
        LocalDateTime debutPrevision = serie.estVide() ? maintenant.truncatedTo(ChronoUnit.HOURS) : serie.fin();
        int horizon = (int) Duration.between(debutPrevision, demain.plusDays(1).atStartOfDay()).toHours();
        SerieTemporelle prevision = modele.predire(serie, horizon);

        double energie = 0;
        double cout = 0;
        for (SerieTemporelle.Point point : prevision.points()) {
            if (point.instant().toLocalDate().equals(demain)) {
                energie += point.valeur();
                cout += point.valeur() * tarif.prixKwh(point.instant());
            }
        }
        Predicteur utilise = modele instanceof PredicteurAutomatique auto ? auto.choisir(serie) : modele;
        Metriques erreur = null;
        String pourquoi = "";
        try {
            erreur = Evaluateur.tester(utilise, serie, HEURES_TESTEES);
        } catch (AnalyseImpossibleException e) {
            pourquoi = "L'erreur se mesure en cachant la dernière journée : il faut au moins 48 h d'historique ("
                    + Formats.duree(HEURE.multipliedBy(serie.taille())) + " disponibles).";
        }
        return new Prevision(modele, utilise, reelle, prevision, demain, energie, cout, erreur, pourquoi,
                apprentissage.corrigees());
    }

    // Remplace les heures anormales par leur valeur habituelle (nettoyage des données avant l'apprentissage).
    private SerieNettoyee sansAnomalies(SerieTemporelle serie) {
        if (serie.taille() <= serie.pointsParJour()) {
            return new SerieNettoyee(serie, 0); // trop court pour savoir ce qui est habituel
        }
        List<Anomalie> anomalies;
        try {
            anomalies = detecteur.detecter(serie);
        } catch (AnalyseImpossibleException e) {
            return new SerieNettoyee(serie, 0); // détecteur indisponible : on garde les données brutes
        }
        SerieTemporelle nettoyee = serie;
        for (Anomalie anomalie : anomalies) {
            int indice = (int) Duration.between(serie.debut(), anomalie.instant()).dividedBy(serie.pas());
            nettoyee = nettoyee.avecValeur(indice, anomalie.valeurNormale());
        }
        return new SerieNettoyee(nettoyee, anomalies.size());
    }

    /**
     * Teste chaque modèle de base sur la dernière journée connue, pour les comparer. Comme pour la
     * prévision, les heures anormales sont d'abord remplacées par leur valeur habituelle.
     *
     * @param maintenant l'instant de l'analyse
     * @return une ligne par modèle (hors modèle automatique)
     */
    public List<ComparaisonModele> comparerModeles(LocalDateTime maintenant) {
        SerieTemporelle serie = sansAnomalies(serieHoraire(maintenant, PROFONDEUR)).serie();
        List<ComparaisonModele> lignes = new ArrayList<>();
        for (Predicteur modele : predicteurs) {
            if (modele instanceof PredicteurAutomatique) {
                continue;
            }
            try {
                lignes.add(new ComparaisonModele(modele, Evaluateur.tester(modele, serie, HEURES_TESTEES), ""));
            } catch (AnalyseImpossibleException e) {
                lignes.add(new ComparaisonModele(modele, null, e.getMessage()));
            }
        }
        return lignes;
    }

    // ----- T8.3 : anomalies -----

    /**
     * Cherche les épisodes de consommation anormale des 7 derniers jours, avec leurs causes probables.
     *
     * @param maintenant l'instant de l'analyse
     * @return les épisodes, du plus récent au plus ancien
     * @throws AnalyseImpossibleException s'il n'y a pas encore assez d'historique
     */
    public List<Episode> anomalies(LocalDateTime maintenant) {
        SerieTemporelle serie = serieHoraire(maintenant, PROFONDEUR);
        LocalDateTime limite = maintenant.minus(PERIODE_RECENTE);
        List<Anomalie> recentes = detecteur.detecter(serie).stream()
                .filter(a -> !a.instant().isBefore(limite)).toList();
        // Les heures anormales qui se suivent forment un seul épisode.
        List<List<Anomalie>> groupes = new ArrayList<>();
        for (Anomalie anomalie : recentes) {
            List<Anomalie> dernier = groupes.isEmpty() ? null : groupes.get(groupes.size() - 1);
            if (dernier != null && dernier.get(dernier.size() - 1).fin().equals(anomalie.instant())) {
                dernier.add(anomalie);
            } else {
                groupes.add(new ArrayList<>(List.of(anomalie)));
            }
        }
        List<Episode> episodes = new ArrayList<>();
        for (List<Anomalie> groupe : groupes) {
            episodes.add(new Episode(groupe, causes(groupe)));
        }
        Collections.reverse(episodes);
        return episodes;
    }

    // Les appareils qui ont consommé le plus en plus que d'habitude (même heure, jours précédents).
    private List<Cause> causes(List<Anomalie> heures) {
        Map<Appareil, Double> surplus = new HashMap<>();
        for (Anomalie anomalie : heures) {
            LocalDateTime h = anomalie.instant();
            Map<Appareil, Double> observe = historique.parAppareil(h, h.plusHours(1));
            List<Map<Appareil, Double>> precedents = new ArrayList<>();
            for (int jour = 1; jour <= 7; jour++) {
                LocalDateTime avant = h.minusDays(jour);
                if (!avant.isBefore(historique.getOrigine())) {
                    precedents.add(historique.parAppareil(avant, avant.plusHours(1)));
                }
            }
            Set<Appareil> appareils = new HashSet<>(observe.keySet());
            precedents.forEach(m -> appareils.addAll(m.keySet()));
            for (Appareil appareil : appareils) {
                double[] habituel = precedents.stream().mapToDouble(m -> m.getOrDefault(appareil, 0.0)).toArray();
                double normal = habituel.length == 0 ? 0 : Statistiques.mediane(habituel);
                surplus.merge(appareil, observe.getOrDefault(appareil, 0.0) - normal, Double::sum);
            }
        }
        return surplus.entrySet().stream()
                .filter(e -> e.getValue() >= SURPLUS_MINIMAL_CAUSE)
                .sorted(Map.Entry.<Appareil, Double>comparingByValue().reversed())
                .limit(CAUSES_MAX)
                .map(e -> new Cause(e.getKey().getNom(), e.getValue()))
                .toList();
    }

    /**
     * Vérifie le détecteur : ajoute un pic de {@link #PIC_DE_VERIFICATION_KWH 3 kWh} à la dernière
     * heure complète, sur une <b>copie</b> des données, et regarde s'il est signalé. Les vraies
     * données ne sont pas modifiées.
     *
     * @param maintenant l'instant de l'analyse
     * @return le résultat de la vérification
     * @throws AnalyseImpossibleException s'il n'y a pas encore assez d'historique
     */
    public VerificationDetection verifierDetection(LocalDateTime maintenant) {
        SerieTemporelle serie = serieHoraire(maintenant, PROFONDEUR);
        if (serie.taille() <= serie.pointsParJour()) {
            throw new AnalyseImpossibleException("La vérification demande plus de 24 h d'historique ("
                    + Formats.duree(HEURE.multipliedBy(serie.taille())) + " disponibles).");
        }
        int derniere = serie.taille() - 1;
        double avant = serie.valeur(derniere);
        SerieTemporelle avecPic = serie.avecValeur(derniere, avant + PIC_DE_VERIFICATION_KWH);
        LocalDateTime instant = serie.instant(derniere);
        Optional<Anomalie> trouvee = detecteur.detecter(avecPic).stream()
                .filter(a -> a.instant().equals(instant)).findFirst();
        return new VerificationDetection(instant, avant, avant + PIC_DE_VERIFICATION_KWH, trouvee.orElse(null));
    }

    // ----- T8.2 : conseils -----

    /**
     * Prépare la « photographie » de la consommation des 7 derniers jours, donnée au recommandeur.
     *
     * @param maintenant  l'instant de l'analyse
     * @param tarifActuel le tarif choisi
     * @return le profil
     */
    public ProfilConsommation profil(LocalDateTime maintenant, Tarif tarifActuel) {
        LocalDateTime debut = maintenant.minus(PERIODE_RECENTE).isAfter(historique.getOrigine())
                ? maintenant.minus(PERIODE_RECENTE) : historique.getOrigine();
        List<Enregistrement> enregistrements = historique.enregistrements(debut, maintenant);
        Map<Appareil, Double> energies = new HashMap<>();
        enregistrements.forEach(e -> energies.merge(e.appareil(), e.energieKwh(), Double::sum));
        Map<Appareil, Map<LocalDate, Double>> pleinJour = Usages.heuresPleinJour(enregistrements);
        Map<Appareil, Double> pieceVide = Usages.heuresPieceVide(enregistrements, journal);

        List<UsageAppareil> usages = new ArrayList<>();
        for (Appareil a : maison.getAppareils()) {
            double heuresPleinJour = pleinJour.getOrDefault(a, Map.of()).values().stream().mapToDouble(Double::doubleValue).sum();
            usages.add(new UsageAppareil(a.getNom(), a.getPiece().map(Piece::getNom).orElse("Sans pièce"), a.getType(),
                    a.getPuissanceNominale(), a.getEtat() == EtatAppareil.ALLUME, energies.getOrDefault(a, 0.0),
                    heuresPleinJour, pieceVide.getOrDefault(a, 0.0), journal.enMarcheDepuis(a, maintenant)));
        }
        List<CoutTarif> couts = new ArrayList<>();
        double coutActuel = 0;
        for (Tarif tarif : tarifs) {
            BilanCout bilan = historique.bilan(debut, maintenant, tarif);
            boolean actuel = tarif.equals(tarifActuel);
            if (actuel) {
                coutActuel = bilan.cout();
            }
            couts.add(new CoutTarif(tarif.getNom(), tarif.decrire(), actuel, bilan.cout(), bilan.energieCreuses(),
                    bilan.coutCreuses()));
        }
        List<EtatPiece> pieces = new ArrayList<>();
        for (Piece piece : maison.getPieces()) {
            boolean voletOuvert = piece.getAppareils(Volet.class).stream().anyMatch(v -> !v.estFerme());
            pieces.add(new EtatPiece(piece.getNom(), voletOuvert, journal.sansMouvementDepuis(piece, maintenant).orElse(null)));
        }
        double energieTotale = energies.values().stream().mapToDouble(Double::doubleValue).sum();
        double prixKwh = energieTotale > 0 && coutActuel > 0 ? coutActuel / energieTotale : tarifActuel.prixKwh(maintenant);
        return new ProfilConsommation(debut, maintenant, prixKwh, usages, couts, pieces,
                serieHoraire(maintenant, PERIODE_RECENTE), Usages.heuresChauffageEtClim(enregistrements));
    }

    /**
     * Demande des conseils d'économie au recommandeur choisi.
     *
     * @param maintenant  l'instant de l'analyse
     * @param tarifActuel le tarif choisi
     * @return les conseils, du plus urgent au moins utile
     */
    public List<Recommandation> recommandations(LocalDateTime maintenant, Tarif tarifActuel) {
        return recommandeur.recommander(profil(maintenant, tarifActuel));
    }

    // ----- T8.5 : règles suggérées -----

    /**
     * Propose des règles à partir des habitudes observées (jusqu'à 14 jours).
     *
     * @param maintenant l'instant de l'analyse
     * @return les règles suggérées qui n'existent pas encore
     */
    public List<SuggestionRegle> suggestions(LocalDateTime maintenant) {
        LocalDateTime debut = maintenant.minus(JournalActivite.CONSERVATION).isAfter(journal.getDebut())
                ? maintenant.minus(JournalActivite.CONSERVATION) : journal.getDebut();
        Observation observation = new Observation(maison, journal, historique.enregistrements(debut, maintenant),
                debut, maintenant);
        return suggesteur.suggerer(observation, regles.getRegles());
    }
}
