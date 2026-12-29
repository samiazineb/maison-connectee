package ma.projet.maisonconnectee.ui;

import java.util.Objects;
import java.util.function.Consumer;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import ma.projet.maisonconnectee.i18n.Messages;
import ma.projet.maisonconnectee.persistance.PersistanceException;
import ma.projet.maisonconnectee.securite.AuthentificationException;
import ma.projet.maisonconnectee.securite.ServiceUtilisateurs;
import ma.projet.maisonconnectee.securite.Utilisateur;

/**
 * Contrôleur de l'écran de connexion ({@code connexion.fxml}).
 *
 * <p>Il transmet l'identifiant et le mot de passe à {@link ServiceUtilisateurs}. Si la connexion
 * réussit, il appelle {@code surConnexion} avec le compte connecté ; sinon il affiche la raison
 * du refus (identifiants incorrects, compte bloqué…). Le mot de passe saisi est effacé après
 * chaque tentative.
 */
public class ControleurConnexion {

    @FXML
    private TextField champIdentifiant;
    @FXML
    private PasswordField champMotDePasse;
    @FXML
    private Label erreur;
    @FXML
    private Button boutonConnexion;
    @FXML
    private Label emplacementBase;

    private ServiceUtilisateurs comptes;
    private Consumer<Utilisateur> surConnexion = u -> { };

    /**
     * Branche le service des comptes et l'action à faire une fois connecté.
     *
     * @param service      le service qui vérifie les identifiants
     * @param base         description de la base utilisée, affichée en petit
     * @param apresConnexion reçoit le compte connecté
     */
    public void preparer(ServiceUtilisateurs service, String base, Consumer<Utilisateur> apresConnexion) {
        this.comptes = Objects.requireNonNull(service);
        this.surConnexion = Objects.requireNonNull(apresConnexion);
        emplacementBase.setText(Messages.t("connexion.base", base));
        Platform.runLater(champIdentifiant::requestFocus);
    }

    @FXML
    private void seConnecter() {
        if (comptes == null) {
            return;
        }
        try {
            Utilisateur utilisateur = comptes.connecter(champIdentifiant.getText(), champMotDePasse.getText());
            masquerErreur();
            surConnexion.accept(utilisateur);
        } catch (AuthentificationException e) {
            afficherErreur(e.getMessage());
        } catch (PersistanceException e) {
            afficherErreur(Messages.t("connexion.baseInjoignable", e.getMessage()));
        } finally {
            champMotDePasse.clear();
        }
    }

    private void afficherErreur(String message) {
        erreur.setText("⚠  " + message);
        erreur.setManaged(true);
        erreur.setVisible(true);
    }

    private void masquerErreur() {
        erreur.setManaged(false);
        erreur.setVisible(false);
    }

    // ----- Accès pour les tests -----

    /**
     * Remplit le formulaire et clique sur « Se connecter ».
     *
     * @param identifiant l'identifiant
     * @param motDePasse  le mot de passe
     */
    public void connecter(String identifiant, String motDePasse) {
        champIdentifiant.setText(identifiant);
        champMotDePasse.setText(motDePasse);
        seConnecter();
    }

    /**
     * Retourne le message d'erreur affiché.
     *
     * @return le message, ou une chaîne vide
     */
    public String getErreur() {
        return erreur.isVisible() ? erreur.getText() : "";
    }
}
