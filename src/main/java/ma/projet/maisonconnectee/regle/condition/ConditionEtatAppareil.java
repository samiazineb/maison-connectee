package ma.projet.maisonconnectee.regle.condition;

import java.time.LocalDateTime;
import java.util.Objects;

import ma.projet.maisonconnectee.domain.Appareil;
import ma.projet.maisonconnectee.domain.EtatAppareil;

/**
 * Condition sur l'état d'un appareil : allumé ou éteint, par exemple « la lampe du couloir est
 * éteinte » (T6.2).
 *
 * <p>Elle évite de commander un appareil pour rien : « SI mouvement ET lampe éteinte ALORS
 * allumer la lampe ».
 */
public class ConditionEtatAppareil implements Condition {

    private final Appareil appareil;
    private final EtatAppareil etatAttendu;

    /**
     * Crée la condition « l'appareil est dans l'état attendu ».
     *
     * @param appareil    l'appareil surveillé
     * @param etatAttendu l'état qui rend la condition vraie
     * @throws NullPointerException si l'appareil ou l'état est {@code null}
     */
    public ConditionEtatAppareil(Appareil appareil, EtatAppareil etatAttendu) {
        this.appareil = Objects.requireNonNull(appareil, "L'appareil est obligatoire");
        this.etatAttendu = Objects.requireNonNull(etatAttendu, "L'état attendu est obligatoire");
    }

    @Override
    public boolean estVerifiee(LocalDateTime instant) {
        return appareil.getEtat() == etatAttendu;
    }

    @Override
    public String decrire() {
        return "« " + appareil.getNom() + " » : " + etatAttendu;
    }

    /**
     * Retourne l'appareil surveillé.
     *
     * @return l'appareil
     */
    public Appareil getAppareil() {
        return appareil;
    }

    /**
     * Retourne l'état qui rend la condition vraie.
     *
     * @return l'état attendu
     */
    public EtatAppareil getEtatAttendu() {
        return etatAttendu;
    }

    @Override
    public String toString() {
        return decrire();
    }
}
