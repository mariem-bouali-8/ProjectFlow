package projectflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Role;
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

    /**
     * Inscription d'un nouveau compte. Le compte créé est toujours un MEMBRE :
     * un chef de projet a tous les droits, il ne peut donc pas s'inscrire librement.
     */
    @PostMapping("/inscription")
    public Utilisateur inscription(@RequestBody NouveauCompte c, HttpSession session) {
        String nom = c.nom() == null ? "" : c.nom().trim();
        String prenom = c.prenom() == null ? "" : c.prenom().trim();
        String email = c.email() == null ? "" : c.email().trim().toLowerCase();
        String mdp = c.motDePasse() == null ? "" : c.motDePasse();

        if (nom.isEmpty() || prenom.isEmpty()) throw new IllegalArgumentException("Le nom et le prénom sont obligatoires.");
        if (nom.length() > 50 || prenom.length() > 50) throw new IllegalArgumentException("Le nom et le prénom font 50 caractères au maximum.");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || email.length() > 100) {
            throw new IllegalArgumentException("Adresse e-mail invalide.");
        }
        if (mdp.length() < 6) throw new IllegalArgumentException("Le mot de passe doit contenir au moins 6 caractères.");
        if (utilisateurs.emailExiste(email)) throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.");

        utilisateurs.creer(nom, prenom, email, mdp, Role.MEMBRE);
        Utilisateur u = utilisateurs.authentifier(email, mdp)
                .orElseThrow(() -> new IllegalStateException("Compte créé mais connexion impossible."));
        session.setAttribute(Acces.CLE_SESSION, u);
        return u;
    }

    public record NouveauCompte(String nom, String prenom, String email, String motDePasse) { }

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
