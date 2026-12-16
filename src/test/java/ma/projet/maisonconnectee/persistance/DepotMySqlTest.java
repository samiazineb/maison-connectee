package ma.projet.maisonconnectee.persistance;

import ma.projet.maisonconnectee.persistance.bd.BaseDeDonnees;
import ma.projet.maisonconnectee.persistance.bd.DaoMySqlTest;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Les mêmes tests que {@link DepotBaseDeDonneesTest}, mais sur un vrai serveur MySQL
 * (base {@code maison_connectee_test}, vidée avant chaque test).
 *
 * <p>Désactivé par défaut. Pour le lancer, après avoir exécuté {@code sql/creer-base-mysql.sql} :
 * <pre>mvnw test -Dmysql=true -Dtest="*MySqlTest"</pre>
 */
@EnabledIfSystemProperty(named = "mysql", matches = "true")
class DepotMySqlTest extends DepotBaseDeDonneesTest {

    @Override
    protected BaseDeDonnees nouvelleBase(String nom) {
        return DaoMySqlTest.baseMySqlDeTest();
    }
}
