
package projectflow.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LivrableServiceTest {

    private LivrableService livrableService;

    @BeforeEach
    void setUp() {
        livrableService = new LivrableService();
    }

    // Test 1 : Toutes les tâches sont terminées
    @Test
    void testValidationAutorisee() {
        assertDoesNotThrow(() ->
            livrableService.verifierValidationLivrable(4, 4)
        );
    }

    // Test 2 : Une tâche n'est pas terminée
    @Test
    void testValidationRefusee() {
        assertThrows(IllegalArgumentException.class, () ->
            livrableService.verifierValidationLivrable(4, 3)
        );
    }

    // Test 3 : Aucune tâche associée
    @Test
    void testAucuneTache() {
        assertThrows(IllegalArgumentException.class, () ->
            livrableService.verifierValidationLivrable(0, 0)
        );
    }

    // Test 4 : Nombre de tâches terminées supérieur au total
    @Test
    void testNombreTachesIncoherent() {
        assertThrows(IllegalArgumentException.class, () ->
            livrableService.verifierValidationLivrable(3, 4)
        );
    }

    // Test 5 : Rejet avec motif renseigné
    @Test
    void testRejetAvecMotif() {
        assertDoesNotThrow(() ->
            livrableService.verifierMotifRejet("Travail incomplet")
        );
    }

    // Test 6 : Rejet sans motif
    @Test
    void testRejetSansMotif() {
        assertThrows(IllegalArgumentException.class, () ->
            livrableService.verifierMotifRejet("")
        );
    }

    // Test 7 : Motif null
    @Test
    void testMotifNull() {
        assertThrows(IllegalArgumentException.class, () ->
            livrableService.verifierMotifRejet(null)
        );
    }
}
