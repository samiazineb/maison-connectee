package ma.projet.maisonconnectee.persistance.bd;

import ma.projet.maisonconnectee.persistance.DepotBaseDeDonnees;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Les mêmes tests que {@link DaoTest}, mais sur un vrai serveur MySQL (base
 * {@code maison_connectee_test}, vidée avant chaque test).
 *
 * <p>Désactivé par défaut. Pour le lancer, après avoir exécuté {@code sql/creer-base-mysql.sql} :
 * <pre>mvnw test -Dmysql=true -Dtest="*MySqlTest"</pre>
 */
@EnabledIfSystemProperty(named = "mysql", matches = "true")
public class DaoMySqlTest extends DaoTest {

    /** La base MySQL de test ; le mot de passe vient de MAISON_BD_MOTDEPASSE (« maison » par défaut). */
    public static BaseDeDonnees baseMySqlDeTest() {
        String motDePasse = System.getenv().getOrDefault("MAISON_BD_MOTDEPASSE", "maison");
        BaseDeDonnees base = new BaseDeDonnees(
                "jdbc:mysql://localhost:3306/maison_connectee_test?rewriteBatchedStatements=true",
                "maison", motDePasse);
        new DepotBaseDeDonnees(base).effacer();
        return base;
    }

    @Override
    protected BaseDeDonnees nouvelleBase(String nom) {
        return baseMySqlDeTest();
    }
}
