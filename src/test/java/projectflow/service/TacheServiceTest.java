
package projectflow.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TacheServiceTest {

    private TacheService tacheService;

    @BeforeEach
    void setUp() {
        tacheService = new TacheService();
    }

    @Test
    void testDatesValides() {
        LocalDate dateTache = LocalDate.now().plusDays(2);
        LocalDate dateJalon = LocalDate.now().plusDays(5);
        LocalDate dateFinProjet = LocalDate.now().plusDays(10);

        assertDoesNotThrow(() ->
            tacheService.verifierEcheances(
                dateTache, dateJalon, dateFinProjet
            )
        );
    }

    @Test
    void testDateTacheApresJalon() {
        LocalDate dateTache = LocalDate.now().plusDays(7);
        LocalDate dateJalon = LocalDate.now().plusDays(5);
        LocalDate dateFinProjet = LocalDate.now().plusDays(10);

        assertThrows(IllegalArgumentException.class, () ->
            tacheService.verifierEcheances(
                dateTache, dateJalon, dateFinProjet
            )
        );
    }

    @Test
    void testDateJalonApresFinProjet() {
        LocalDate dateTache = LocalDate.now().plusDays(2);
        LocalDate dateJalon = LocalDate.now().plusDays(12);
        LocalDate dateFinProjet = LocalDate.now().plusDays(10);

        assertThrows(IllegalArgumentException.class, () ->
            tacheService.verifierEcheances(
                dateTache, dateJalon, dateFinProjet
            )
        );
    }

    @Test
    void testMessageContientDateDuJalon() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () ->
            tacheService.verifierEcheances(
                LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 15), LocalDate.of(2026, 12, 15)
            )
        );
        assertTrue(e.getMessage().contains("15/11/2026"));
    }

    @Test
    void testDateManquante() {
        LocalDate dateJalon = LocalDate.now().plusDays(5);
        LocalDate dateFinProjet = LocalDate.now().plusDays(10);

        assertThrows(IllegalArgumentException.class, () ->
            tacheService.verifierEcheances(
                null, dateJalon, dateFinProjet
            )
        );
    }

    @Test
    void testDatePasseeAcceptee() {
        LocalDate dateTache = LocalDate.now().minusDays(5);
        LocalDate dateJalon = LocalDate.now().minusDays(2);
        LocalDate dateFinProjet = LocalDate.now().plusDays(5);

        assertDoesNotThrow(() ->
            tacheService.verifierEcheances(
                dateTache, dateJalon, dateFinProjet
            )
        );
    }

    @Test
    void testTacheEnRetard() {
        assertTrue(
            tacheService.estEnRetard(
                LocalDate.now().minusDays(2), "EN_COURS"
            )
        );
    }

    @Test
    void testTacheTermineePasEnRetard() {
        assertFalse(
            tacheService.estEnRetard(
                LocalDate.now().minusDays(2), "TERMINEE"
            )
        );
    }

    @Test
    void testTacheAvecEcheanceFuturePasEnRetard() {
        assertFalse(
            tacheService.estEnRetard(
                LocalDate.now().plusDays(5), "A_FAIRE"
            )
        );
    }
}
