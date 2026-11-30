package projectflow;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Démarre toute l'application : nécessite MySQL en marche avec la base suivi_projets.
 * Désactivé par défaut pour que « mvn test » fonctionne sans base (les tests des services suffisent).
 */
@SpringBootTest
@Disabled("Nécessite une base MySQL en marche")
class ProjectflowApplicationTests {

	@Test
	void contextLoads() {
	}

}
