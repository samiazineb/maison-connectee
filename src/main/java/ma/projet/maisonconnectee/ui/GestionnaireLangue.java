package ma.projet.maisonconnectee.ui;

import java.util.Objects;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import ma.projet.maisonconnectee.i18n.Langue;
import ma.projet.maisonconnectee.i18n.Messages;

/**
 * Retient la langue de l'interface (T11.2), comme {@link GestionnaireTheme} retient le thème.
 *
 * <p>C'est une <b>propriété observable</b> JavaFX : la fenêtre principale l'écoute et se
 * reconstruit dans la nouvelle langue dès qu'elle change.
 */
public class GestionnaireLangue {

    private final ObjectProperty<Langue> langue = new SimpleObjectProperty<>(this, "langue", Messages.langue());

    /** Crée le gestionnaire ; chaque changement de langue est transmis aux textes ({@link Messages}). */
    public GestionnaireLangue() {
        langue.addListener((obs, ancienne, nouvelle) -> Messages.utiliser(nouvelle));
    }

    /** @return la propriété « langue », à écouter pour réagir à un changement */
    public ObjectProperty<Langue> langueProperty() {
        return langue;
    }

    /** @return la langue actuelle */
    public Langue getLangue() {
        return langue.get();
    }

    /**
     * Change la langue de l'interface.
     *
     * @param nouvelle la langue voulue
     */
    public void setLangue(Langue nouvelle) {
        langue.set(Objects.requireNonNull(nouvelle));
    }
}
