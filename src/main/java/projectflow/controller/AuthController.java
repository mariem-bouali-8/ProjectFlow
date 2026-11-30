package projectflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Utilisateur;
import projectflow.repository.UtilisateurRepository;
import projectflow.web.Acces;
import projectflow.web.Erreurs;

/** Connexion / déconnexion. L'utilisateur connecté est gardé dans la session HTTP. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record Identifiants(String email, String motDePasse) { }

    private final UtilisateurRepository utilisateurs;
    private final Acces acces;

    public AuthController(UtilisateurRepository utilisateurs, Acces acces) {
        this.utilisateurs = utilisateurs;
        this.acces = acces;
    }

    @PostMapping("/connexion")
    public Utilisateur connexion(@RequestBody Identifiants id, HttpSession session) {
        if (id.email() == null || id.email().isBlank() || id.motDePasse() == null || id.motDePasse().isEmpty()) {
            throw new IllegalArgumentException("Veuillez saisir l'e-mail et le mot de passe.");
        }
        Utilisateur u = utilisateurs.authentifier(id.email().trim(), id.motDePasse())
                .orElseThrow(() -> new Erreurs.NonConnecte("E-mail ou mot de passe incorrect."));
        session.setAttribute(Acces.CLE_SESSION, u);
        return u;
    }

    /** Qui est connecté ? (utilisé par chaque page au chargement) */
    @GetMapping("/moi")
    public Utilisateur moi(HttpSession session) {
        return acces.connecte(session);
    }

    @PostMapping("/deconnexion")
    public ResponseEntity<Void> deconnexion(HttpSession session) {
        session.invalidate();
        return ResponseEntity.noContent().build();
    }
}
