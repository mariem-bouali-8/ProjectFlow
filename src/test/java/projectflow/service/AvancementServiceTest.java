
package projectflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AvancementServiceTest {

    private AvancementService avancementService;

    @BeforeEach
    void setUp() {
        avancementService = new AvancementService();
    }

    // Test 1 : Avancement de 50 %
    @Test
    void testAvancement50Pourcent() {
        double resultat =
            avancementService.calculerAvancement(100, 50);

        assertEquals(50.0, resultat, 0.001);
    }

    // Test 2 : Projet terminé à 100 %
    @Test
    void testAvancement100Pourcent() {
        double resultat =
            avancementService.calculerAvancement(100, 100);

        assertEquals(100.0, resultat, 0.001);
    }

    // Test 3 : Projet non commencé
    @Test
    void testAvancementZeroPourcent() {
        double resultat =
            avancementService.calculerAvancement(100, 0);

        assertEquals(0.0, resultat, 0.001);
    }

    // Test 4 : Poids total égal à zéro
    @Test
    void testPoidsTotalZero() {
        assertThrows(IllegalArgumentException.class, () ->
            avancementService.calculerAvancement(0, 0)
        );
    }

    // Test 5 : Poids terminé supérieur au poids total
    @Test
    void testPoidsTermineSuperieurTotal() {
        assertThrows(IllegalArgumentException.class, () ->
            avancementService.calculerAvancement(100, 120)
        );
    }

    // Test 6 : Poids négatif
    @Test
    void testPoidsNegatif() {
        assertThrows(IllegalArgumentException.class, () ->
            avancementService.calculerAvancement(-100, 20)
        );
    }
}
