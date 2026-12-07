package ma.projet.maisonconnectee.regle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.actionneur.Lampe;
import ma.projet.maisonconnectee.domain.capteur.CapteurMouvement;
import ma.projet.maisonconnectee.domain.capteur.CapteurTemperature;
import ma.projet.maisonconnectee.regle.condition.Comparateur;
import ma.projet.maisonconnectee.regle.condition.Condition;
import ma.projet.maisonconnectee.regle.condition.ConditionDepuis;
import ma.projet.maisonconnectee.regle.condition.ConditionDetection;
import ma.projet.maisonconnectee.regle.condition.ConditionEtatAppareil;
import ma.projet.maisonconnectee.regle.condition.ConditionHeure;
import ma.projet.maisonconnectee.regle.condition.ConditionNon;
import ma.projet.maisonconnectee.regle.condition.ConditionSeuil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** T10.1 : les conditions des règles (SI ...). */
class ConditionTest {

    private static final LocalDateTime JOUR = LocalDateTime.of(2026, 12, 7, 0, 0);

    @ParameterizedTest(name = "plage 22h-6h à {0} : {1}")
    @CsvSource({"23:30, true", "02:00, true", "06:00, false", "12:00, false", "22:00, true"})
    void plageQuiPasseMinuit(String heure, boolean attendu) {
        Condition nuit = new ConditionHeure(LocalTime.of(22, 0), LocalTime.of(6, 0));
        LocalTime h = LocalTime.parse(heure);
        assertTrue(nuit.estVerifiee(JOUR.with(h)) == attendu);
    }

    @Test
    @DisplayName("Seuil sur un capteur de température")
    void seuil() {
        CapteurTemperature capteur = new CapteurTemperature("Température");
        Condition chaud = new ConditionSeuil(capteur, Comparateur.SUPERIEUR, 28);
        capteur.setMesure(30.0);
        assertTrue(chaud.estVerifiee(JOUR));
        capteur.setMesure(28.0);
        assertFalse(chaud.estVerifiee(JOUR), "> est strict");
        assertTrue(new ConditionSeuil(capteur, Comparateur.SUPERIEUR_OU_EGAL, 28).estVerifiee(JOUR));
    }

    @Test
    @DisplayName("Combinaisons ET / OU / NON")
    void combinaisons() {
        Lampe lampe = new Lampe("Lampe");
        CapteurMouvement mouvement = new CapteurMouvement("Mouvement");
        Condition allumee = new ConditionEtatAppareil(lampe, EtatAppareil.ALLUME);
        Condition detecte = new ConditionDetection(mouvement);

        mouvement.setMesure(true);
        assertFalse(allumee.et(detecte).estVerifiee(JOUR));
        assertTrue(allumee.ou(detecte).estVerifiee(JOUR));
        assertTrue(new ConditionNon(allumee).estVerifiee(JOUR));
        lampe.allumer();
        assertTrue(allumee.et(detecte).estVerifiee(JOUR));
    }

    @Test
    @DisplayName("« Depuis » : la condition doit rester vraie pendant toute la durée (Décorateur)")
    void depuis() {
        CapteurMouvement mouvement = new CapteurMouvement("Mouvement");
        Condition calme = new ConditionDepuis(new ConditionDetection(mouvement, false), Duration.ofMinutes(10));
        mouvement.setMesure(false);
        assertFalse(calme.estVerifiee(JOUR));
        assertFalse(calme.estVerifiee(JOUR.plusMinutes(9)));
        assertTrue(calme.estVerifiee(JOUR.plusMinutes(10)));
        mouvement.setMesure(true);
        assertFalse(calme.estVerifiee(JOUR.plusMinutes(11)), "un mouvement remet le compteur à zéro");
        mouvement.setMesure(false);
        assertFalse(calme.estVerifiee(JOUR.plusMinutes(12)));
        assertTrue(calme.estVerifiee(JOUR.plusMinutes(22)));
    }
}
