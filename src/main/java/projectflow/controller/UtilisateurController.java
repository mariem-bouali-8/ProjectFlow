package projectflow.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Role;
import projectflow.model.Utilisateur;
import projectflow.repository.UtilisateurRepository;
import projectflow.web.Acces;

/** GET /api/utilisateurs/membres : liste des membres, pour l'affectation des tâches (chef). */
@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private final UtilisateurRepository utilisateurs;
    private final Acces acces;

    public UtilisateurController(UtilisateurRepository utilisateurs, Acces acces) {
        this.utilisateurs = utilisateurs;
        this.acces = acces;
    }

    @GetMapping("/membres")
    public List<Utilisateur> membres(HttpSession session) {
        acces.chef(session);
        return utilisateurs.trouverParRole(Role.MEMBRE);
    }
}
