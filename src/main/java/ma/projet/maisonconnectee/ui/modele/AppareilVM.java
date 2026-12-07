package ma.projet.maisonconnectee.ui.modele;

import java.util.Locale;
import java.util.Objects;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;

import ma.projet.maisonconnectee.ui.Libelles;
import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.actionneur.Serrure;
import ma.projet.maisonconnectee.domain.capacite.Allumable;
import ma.projet.maisonconnectee.domain.capacite.Reglable;
import ma.projet.maisonconnectee.domain.capacite.Variable;
import ma.projet.maisonconnectee.domain.capteur.Capteur;

/**
 * « Modèle de vue » d'un appareil : le pont entre le domaine et l'écran (T3.2).
 *
 * <p>Le domaine (phase 1) est du Java pur, sans JavaFX : c'est voulu, il reste simple et
 * testable. Mais les contrôles JavaFX (interrupteur, curseur...) fonctionnent avec des
 * <b>propriétés observables</b>. Cette classe expose donc l'état d'un {@link Appareil} sous
 * forme de propriétés JavaFX (pattern <b>MVVM</b>, Model-View-ViewModel) :
 * <ul>
 *   <li>quand l'écran change une propriété (clic sur l'interrupteur), le ViewModel applique
 *       le changement au <b>vrai</b> appareil ({@code allumer()}, {@code setNiveau()}...) ;</li>
 *   <li>quand l'appareil change ailleurs (simulation, règle, autre écran), {@link #rafraichir()}
 *       recopie son état dans les propriétés, et l'écran se met à jour tout seul.</li>
 * </ul>
 */
public class AppareilVM {

    private final Appareil appareil;

    private final BooleanProperty allume = new SimpleBooleanProperty(this, "allume");
    private final DoubleProperty niveau = new SimpleDoubleProperty(this, "niveau");
    private final DoubleProperty consigne = new SimpleDoubleProperty(this, "consigne");
    private final BooleanProperty verrouille = new SimpleBooleanProperty(this, "verrouille");
    private final ReadOnlyStringWrapper details = new ReadOnlyStringWrapper(this, "details");
    private final ReadOnlyStringWrapper puissance = new ReadOnlyStringWrapper(this, "puissance");

    // Vrai pendant rafraichir() : évite de renvoyer au modèle une valeur qui vient de lui.
    private boolean rafraichissementEnCours;

    /**
     * Crée le ViewModel d'un appareil et le synchronise avec lui.
     *
     * @param appareil l'appareil du domaine
     */
    public AppareilVM(Appareil appareil) {
        this.appareil = Objects.requireNonNull(appareil);
        rafraichir();

        // Écran -> modèle : chaque propriété modifiable applique sa valeur au vrai appareil.
        allume.addListener((obs, ancien, valeur) -> appliquer(() -> {
            Allumable a = (Allumable) appareil;
            if (valeur) {
                a.allumer();
            } else {
                a.eteindre();
            }
        }));
        niveau.addListener((obs, ancien, valeur) ->
                appliquer(() -> ((Variable) appareil).setNiveau((int) Math.round(valeur.doubleValue()))));
        consigne.addListener((obs, ancien, valeur) ->
                appliquer(() -> ((Reglable) appareil).setValeurCible(arrondirDemi(valeur.doubleValue()))));
        verrouille.addListener((obs, ancien, valeur) -> appliquer(() -> {
            Serrure s = (Serrure) appareil;
            if (valeur) {
                s.verrouiller();
            } else {
                s.deverrouiller();
            }
        }));
    }

    // Applique une action sur le modèle, sauf si le changement vient justement du modèle.
    private void appliquer(Runnable action) {
        if (rafraichissementEnCours) {
            return;
        }
        action.run();
        rafraichir(); // relit le modèle : valeurs arrondies, puissance et détails à jour
    }

    /** Modèle -> écran : recopie l'état actuel de l'appareil dans les propriétés. */
    public final void rafraichir() {
        rafraichissementEnCours = true;
        try {
            if (appareil instanceof Allumable a) {
                allume.set(a.estAllume());
            }
            if (appareil instanceof Variable v) {
                niveau.set(v.getNiveau());
            }
            if (appareil instanceof Reglable r) {
                consigne.set(r.getValeurCible());
            }
            if (appareil instanceof Serrure s) {
                verrouille.set(s.estVerrouillee());
            }
            details.set(Libelles.details(appareil));
            puissance.set(formaterWatts(appareil.getPuissanceActuelle()));
        } finally {
            rafraichissementEnCours = false;
        }
    }

    private static double arrondirDemi(double valeur) {
        return Math.round(valeur * 2) / 2.0;
    }

    private static String formaterWatts(double watts) {
        return watts == Math.rint(watts)
                ? String.format(Locale.ROOT, "%d W", (long) watts)
                : String.format(Locale.ROOT, "%.1f W", watts);
    }

    // ----- Ce que l'appareil sait faire (pour choisir les contrôles à afficher) -----

    /** @return {@code true} si l'appareil s'allume et s'éteint */
    public boolean estAllumable() {
        return appareil instanceof Allumable;
    }

    /** @return {@code true} si l'appareil a un niveau de 0 à 100 % */
    public boolean estVariable() {
        return appareil instanceof Variable;
    }

    /** @return {@code true} si l'appareil a une consigne (température) */
    public boolean estReglable() {
        return appareil instanceof Reglable;
    }

    /** @return {@code true} si l'appareil est une serrure */
    public boolean estSerrure() {
        return appareil instanceof Serrure;
    }

    /** @return {@code true} si l'appareil est un capteur */
    public boolean estCapteur() {
        return appareil instanceof Capteur<?>;
    }

    /**
     * Retourne la capacité « réglable » de l'appareil, pour connaître ses bornes et son unité.
     *
     * @return l'appareil vu comme {@link Reglable}
     * @throws ClassCastException si l'appareil n'est pas réglable
     */
    public Reglable getReglable() {
        return (Reglable) appareil;
    }

    /**
     * Retourne l'appareil du domaine.
     *
     * @return l'appareil
     */
    public Appareil getAppareil() {
        return appareil;
    }

    // ----- Propriétés JavaFX -----

    /** @return allumé / éteint (appareils {@link Allumable} uniquement) */
    public BooleanProperty allumeProperty() {
        return allume;
    }

    /** @return niveau de 0 à 100 (appareils {@link Variable} uniquement) */
    public DoubleProperty niveauProperty() {
        return niveau;
    }

    /** @return consigne de température (appareils {@link Reglable} uniquement) */
    public DoubleProperty consigneProperty() {
        return consigne;
    }

    /** @return verrouillée / déverrouillée (serrures uniquement) */
    public BooleanProperty verrouilleProperty() {
        return verrouille;
    }

    /** @return les détails affichés, par exemple « intensité 50 % » (lecture seule) */
    public ReadOnlyStringProperty detailsProperty() {
        return details.getReadOnlyProperty();
    }

    /** @return la puissance actuelle, par exemple « 12 W » (lecture seule) */
    public ReadOnlyStringProperty puissanceProperty() {
        return puissance.getReadOnlyProperty();
    }
}
