package ma.projet.maisonconnectee.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import ma.projet.maisonconnectee.ia.anomalie.DetecteurIQR;
import ma.projet.maisonconnectee.ia.anomalie.DetecteurScoreZ;
import ma.projet.maisonconnectee.ia.prediction.Evaluateur;
import ma.projet.maisonconnectee.ia.prediction.Metriques;
import ma.projet.maisonconnectee.ia.prediction.PredicteurAutomatique;
import ma.projet.maisonconnectee.ia.prediction.PredicteurMoyenneMobile;
import ma.projet.maisonconnectee.ia.prediction.PredicteurNaif;
import ma.projet.maisonconnectee.ia.prediction.PredicteurRegression;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** T10.1 : l'IA analytique (prévision et détection d'anomalies) sur des séries connues. */
class IATest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 1, 0, 0);
    private static final Duration HEURE = Duration.ofHours(1);

    /** Une journée type répétée : 0,05 kWh/h, plus 1,5 kWh/h l'après-midi, avec une tendance. */
    private static SerieTemporelle synthetique(int jours, double tendanceParJour) {
        double[] v = new double[jours * 24];
        for (int i = 0; i < v.length; i++) {
            int h = i % 24;
            v[i] = 0.05 + (h >= 13 && h < 18 ? 1.5 : 0) + tendanceParJour * i / 24.0;
        }
        return SerieTemporelle.depuis(DEBUT, HEURE, v);
    }

    static Stream<Predicteur> predicteurs() {
        return Stream.of(new PredicteurMoyenneMobile(7), new PredicteurNaif(), new PredicteurRegression());
    }

    @ParameterizedTest(name = "{0} : prévision de la bonne longueur, jamais négative")
    @MethodSource("predicteurs")
    void prevision(Predicteur predicteur) {
        SerieTemporelle serie = synthetique(3, 0);
        SerieTemporelle prevision = predicteur.predire(serie, 30);
        assertEquals(30, prevision.taille());
        assertEquals(serie.fin(), prevision.debut());
        assertTrue(prevision.points().stream().allMatch(p -> p.valeur() >= 0));
    }

    @Test
    @DisplayName("La moyenne mobile est exacte sur une journée qui se répète (MAE nulle)")
    void moyenneMobileExacte() {
        Metriques m = Evaluateur.tester(new PredicteurMoyenneMobile(7), synthetique(3, 0), 24);
        assertEquals(0, m.mae(), 1e-9);
        assertTrue(m.mae() <= m.rmse() + 1e-12);
    }

    @Test
    @DisplayName("Le prédicteur automatique choisit le modèle qui se trompe le moins")
    void choixAutomatique() {
        PredicteurMoyenneMobile mm = new PredicteurMoyenneMobile(7);
        PredicteurRegression reg = new PredicteurRegression();
        PredicteurAutomatique auto = new PredicteurAutomatique(List.of(mm, new PredicteurNaif(), reg));
        assertSame(mm, auto.choisir(synthetique(3, 0)), "cycle parfait : moyenne mobile");
        assertSame(reg, auto.choisir(synthetique(6, 0.2)), "tendance : régression");
    }

    @Test
    @DisplayName("Historique trop court ou horizon nul : refus clair")
    void casLimites() {
        PredicteurMoyenneMobile mm = new PredicteurMoyenneMobile(7);
        assertThrows(AnalyseImpossibleException.class,
                () -> mm.predire(SerieTemporelle.depuis(DEBUT, HEURE, 1, 2, 3), 5));
        assertThrows(IllegalArgumentException.class, () -> mm.predire(synthetique(3, 0), 0));
    }

    static Stream<DetecteurAnomalie> detecteurs() {
        return Stream.of(new DetecteurScoreZ(), new DetecteurIQR());
    }

    @ParameterizedTest(name = "{0} : pas de fausse alerte, le pic est trouvé")
    @MethodSource("detecteurs")
    void detection(DetecteurAnomalie detecteur) {
        SerieTemporelle normale = synthetique(5, 0);
        assertTrue(detecteur.detecter(normale).isEmpty(), "aucune fausse alerte sur des jours normaux");

        int pic = 4 * 24 + 3; // le 5e jour à 3 h du matin
        SerieTemporelle avecPic = normale.avecValeur(pic, normale.valeur(pic) + 3);
        List<Anomalie> anomalies = detecteur.detecter(avecPic);
        assertTrue(anomalies.stream().anyMatch(a -> a.instant().equals(avecPic.instant(pic))),
                "le pic de +3 kWh est signalé : " + anomalies);
    }
}
