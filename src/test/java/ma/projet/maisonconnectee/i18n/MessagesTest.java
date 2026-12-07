package ma.projet.maisonconnectee.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ma.projet.maisonconnectee.agent.Assistant;
import ma.projet.maisonconnectee.consommation.Periode;
import ma.projet.maisonconnectee.domain.EtatAppareil;
import ma.projet.maisonconnectee.domain.TypeAppareil;
import ma.projet.maisonconnectee.domain.action.Operation;
import ma.projet.maisonconnectee.ia.Recommandation;
import ma.projet.maisonconnectee.regle.Priorite;
import ma.projet.maisonconnectee.ui.Vue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * T11.2 : les fichiers de traduction FR / EN / AR.
 *
 * <p>Le français est la langue de référence : chaque autre langue doit avoir exactement les
 * mêmes clés, avec les mêmes paramètres {0}, {1}… Sinon un texte apparaîtrait en français au
 * milieu d'un écran anglais, ou une valeur calculée disparaîtrait de la phrase.
 */
class MessagesTest {

    private static final Pattern PARAMETRE = Pattern.compile("\\{(\\d+)}");

    @AfterEach
    void revenirAuFrancais() {
        Messages.utiliser(Langue.FRANCAIS);
    }

    private static ResourceBundle fichier(Langue langue) {
        Locale locale = langue == Langue.FRANCAIS ? Locale.ROOT : langue.getLocale();
        return ResourceBundle.getBundle("i18n.messages", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }

    private static Set<String> parametres(String texte) {
        Set<String> trouves = new TreeSet<>();
        Matcher m = PARAMETRE.matcher(texte);
        while (m.find()) {
            trouves.add(m.group(1));
        }
        return trouves;
    }

    @ParameterizedTest(name = "{0} a les mêmes clés et paramètres que le français")
    @EnumSource(value = Langue.class, names = {"ANGLAIS", "ARABE"})
    void memesClesQueLeFrancais(Langue langue) {
        ResourceBundle francais = fichier(Langue.FRANCAIS);
        ResourceBundle traduit = fichier(langue);
        assertEquals(new TreeSet<>(francais.keySet()), new TreeSet<>(traduit.keySet()),
                "clés différentes dans messages_" + langue.getCode() + ".properties");
        List<String> problemes = new ArrayList<>();
        for (String cle : francais.keySet()) {
            if (!parametres(francais.getString(cle)).equals(parametres(traduit.getString(cle)))) {
                problemes.add(cle);
            }
            if (traduit.getString(cle).isBlank()) {
                problemes.add(cle + " (vide)");
            }
        }
        assertTrue(problemes.isEmpty(), "paramètres différents : " + problemes);
    }

    @ParameterizedTest(name = "chaque valeur d'énumération affichée a un texte en {0}")
    @EnumSource(Langue.class)
    void enumerationsTraduites(Langue langue) {
        ResourceBundle textes = fichier(langue);
        List<String> attendues = new ArrayList<>();
        for (TypeAppareil t : TypeAppareil.values()) {
            attendues.add("type." + t.name());
        }
        for (Operation o : Operation.values()) {
            attendues.add("operation." + o.name());
        }
        for (EtatAppareil e : EtatAppareil.values()) {
            attendues.add("etat." + e.name());
        }
        for (Priorite p : Priorite.values()) {
            attendues.add("priorite." + p.name());
        }
        for (Periode p : Periode.values()) {
            attendues.add("periode." + p.name());
        }
        for (Recommandation.Categorie c : Recommandation.Categorie.values()) {
            attendues.add("categorie." + c.name());
        }
        for (Assistant.Mode m : Assistant.Mode.values()) {
            attendues.add("assistant.mode." + m.name());
        }
        for (Vue v : Vue.values()) {
            attendues.add("vue." + v.name() + ".titre");
            attendues.add("vue." + v.name() + ".sousTitre");
        }
        List<String> manquantes = attendues.stream().filter(cle -> !textes.containsKey(cle)).toList();
        assertTrue(manquantes.isEmpty(), "manquantes : " + manquantes);
    }

    @Test
    @DisplayName("Changer de langue change les textes ; les paramètres sont remplacés")
    void changerDeLangue() {
        Messages.utiliser(Langue.FRANCAIS);
        assertEquals("Réglages", Messages.t("vue.REGLAGES.titre"));
        assertEquals("Règle « Veilleuse » déclenchée à 23:12",
                Messages.t("toast.regle.titre", Messages.t("cite", "Veilleuse"), "23:12"));

        Messages.utiliser(Langue.ANGLAIS);
        assertEquals(Langue.ANGLAIS, Messages.langue());
        assertEquals("Settings", Messages.t("vue.REGLAGES.titre"));
        assertEquals("Rule \"Night light\" triggered at 23:12",
                Messages.t("toast.regle.titre", Messages.t("cite", "Night light"), "23:12"));

        Messages.utiliser(Langue.ARABE);
        assertEquals("الإعدادات", Messages.t("vue.REGLAGES.titre"));
    }

    @Test
    @DisplayName("Une apostrophe ne gêne pas le remplacement des paramètres")
    void apostrophes() {
        Messages.utiliser(Langue.FRANCAIS);
        String texte = Messages.t("analyses.corrigees", 3);
        assertTrue(texte.startsWith("Les 3 heures anormales"), texte);
        assertTrue(texte.contains("l'apprentissage"), texte);
    }

    @Test
    @DisplayName("Une clé inconnue s'affiche telle quelle, sans planter l'écran")
    void cleInconnue() {
        assertEquals("cle.qui.n.existe.pas", Messages.t("cle.qui.n.existe.pas"));
        assertFalse(Messages.existe("cle.qui.n.existe.pas"));
        assertTrue(Messages.existe("app.titre"));
    }

    @Test
    @DisplayName("Seul l'arabe s'écrit de droite à gauche ; un code inconnu donne le français")
    void langues() {
        assertTrue(Langue.ARABE.estDeDroiteAGauche());
        assertFalse(Langue.ANGLAIS.estDeDroiteAGauche());
        assertFalse(Langue.FRANCAIS.estDeDroiteAGauche());
        assertEquals(Langue.ANGLAIS, Langue.depuis("en"));
        assertEquals(Langue.ARABE, Langue.depuis("AR"));
        assertEquals(Langue.FRANCAIS, Langue.depuis("klingon"));
        assertEquals(Langue.FRANCAIS, Langue.depuis(null));
    }
}
