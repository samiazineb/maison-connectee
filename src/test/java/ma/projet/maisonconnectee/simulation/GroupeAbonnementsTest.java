package ma.projet.maisonconnectee.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * T11.2 : les abonnements des écrans. Quand l'interface est reconstruite (changement de
 * langue), les anciens écrans doivent arrêter d'écouter le bus, sinon ils continueraient à
 * recevoir les évènements en mémoire.
 */
class GroupeAbonnementsTest {

    private static final TicTacEvenement TIC = new TicTacEvenement(LocalDateTime.of(2026, 12, 7, 8, 0));

    private final EventBus bus = new EventBus();
    private final List<String> recus = new ArrayList<>();

    @Test
    @DisplayName("Un abonnement résilié ne reçoit plus rien")
    void resilier() {
        Abonnement abonnement = bus.abonner(TicTacEvenement.class, e -> recus.add("a"));
        bus.publier(TIC);
        abonnement.resilier();
        bus.publier(TIC);
        assertEquals(List.of("a"), recus);
    }

    @Test
    @DisplayName("toutResilier() coupe tous les abonnements du groupe, et seulement eux")
    void toutResilier() {
        GroupeAbonnements ecrans = new GroupeAbonnements(bus);
        ecrans.abonner(TicTacEvenement.class, e -> recus.add("écran 1"));
        ecrans.abonner(TicTacEvenement.class, e -> recus.add("écran 2"));
        bus.abonner(TicTacEvenement.class, e -> recus.add("moteur"));
        assertEquals(2, ecrans.taille());

        ecrans.toutResilier();
        bus.publier(TIC);
        assertEquals(List.of("moteur"), recus, "le moteur, abonné hors du groupe, écoute toujours");
        assertEquals(0, ecrans.taille());
    }

    @Test
    @DisplayName("Résilier un seul abonnement du groupe le retire du groupe")
    void resilierUn() {
        GroupeAbonnements ecrans = new GroupeAbonnements(bus);
        Abonnement premier = ecrans.abonner(TicTacEvenement.class, e -> recus.add("1"));
        ecrans.abonner(TicTacEvenement.class, e -> recus.add("2"));
        premier.resilier();
        bus.publier(TIC);
        assertEquals(List.of("2"), recus);
        assertEquals(1, ecrans.taille());
    }
}
