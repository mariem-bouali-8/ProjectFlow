
package projectflow.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import projectflow.model.Role;

class RoleServiceTest {

    private RoleService roleService;

    @BeforeEach
    void setUp() {
        roleService = new RoleService();
    }

    @Test
    void testChefPeutGererProjet() {
        assertTrue(roleService.peutGererProjet(Role.CHEF_PROJET));
    }

    @Test
    void testMembreNePeutPasGererProjet() {
        assertFalse(roleService.peutGererProjet(Role.MEMBRE));
    }

    @Test
    void testChefPeutModifierTouteTache() {
        assertTrue(roleService.peutModifierTache(Role.CHEF_PROJET, false));
    }

    @Test
    void testMembrePeutModifierSaPropreTache() {
        assertTrue(roleService.peutModifierTache(Role.MEMBRE, true));
    }

    @Test
    void testMembreNePeutPasModifierTacheAutre() {
        assertFalse(roleService.peutModifierTache(Role.MEMBRE, false));
    }

    @Test
    void testChefPeutValiderLivrable() {
        assertTrue(roleService.peutValiderLivrable(Role.CHEF_PROJET));
    }

    @Test
    void testMembreNePeutPasValiderLivrable() {
        assertFalse(roleService.peutValiderLivrable(Role.MEMBRE));
    }

    @Test
    void testMembrePeutSoumettreLivrable() {
        assertTrue(roleService.peutSoumettreLivrable(Role.MEMBRE));
    }

    @Test
    void testChefNePeutPasSoumettreLivrable() {
        assertFalse(roleService.peutSoumettreLivrable(Role.CHEF_PROJET));
    }
}
