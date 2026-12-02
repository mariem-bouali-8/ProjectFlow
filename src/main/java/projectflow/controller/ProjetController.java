package projectflow.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Jalon;
import projectflow.model.Projet;
import projectflow.model.Role;
import projectflow.model.Utilisateur;
import projectflow.repository.JalonRepository;
import projectflow.repository.ProjetRepository;
import projectflow.service.TacheService;
import projectflow.web.Acces;
import projectflow.web.Avancements;
import projectflow.web.Erreurs;

/**
 * API des projets. Chaque utilisateur peut avoir plusieurs projets, avec un rôle différent dans chacun.
 *  GET    /api/projets                 mes projets (chef ou membre) + rôle + avancement (R2)
 *  POST   /api/projets                 créer un projet : on en devient le chef, un code d'invitation est généré
 *  POST   /api/projets/rejoindre       rejoindre un projet avec son code : on en devient membre
 *  PUT    /api/projets/{id}/ouvrir     ouvrir (travailler sur) un de mes projets
 *  PUT    /api/projets/{id}            modifier (chef) -> la fin du projet ne peut pas passer avant un jalon (R1)
 *  DELETE /api/projets/{id}            supprimer (chef, seulement s'il n'a plus de jalon)
 */
@RestController
@RequestMapping("/api/projets")
public class ProjetController {

    /** codeInvitation n'est envoyé qu'au chef du projet (c'est lui qui le transmet aux membres). */
    public record ProjetVue(int idProjet, String titre, String description, LocalDate dateDebut, LocalDate dateFin,
                            int idChef, String nomChef, String role, boolean ouvert, String codeInvitation,
                            int nbMembres, int nbJalons, int avancement) { }

    public record ProjetForm(String titre, String description, LocalDate dateDebut, LocalDate dateFin) { }

    public record CodeForm(String code) { }

    private final ProjetRepository projets;
    private final JalonRepository jalons;
    private final TacheService tacheService;
    private final Avancements avancements;
    private final Acces acces;

    public ProjetController(ProjetRepository projets, JalonRepository jalons, TacheService tacheService,
                            Avancements avancements, Acces acces) {
        this.projets = projets;
        this.jalons = jalons;
        this.tacheService = tacheService;
        this.avancements = avancements;
        this.acces = acces;
    }

    @GetMapping
    public List<ProjetVue> lister(HttpSession session) {
        Utilisateur u = acces.connecte(session);
        Object ouvert = session.getAttribute(Acces.CLE_PROJET);
        List<ProjetVue> vues = new ArrayList<>();
        for (Projet p : projets.trouverPourUtilisateur(u.idUtilisateur())) {
            boolean chef = p.idChef() == u.idUtilisateur();
            List<Jalon> js = jalons.trouverParProjet(p.idProjet());
            vues.add(new ProjetVue(p.idProjet(), p.titre(), p.description(), p.dateDebut(), p.dateFin(),
                    p.idChef(), p.nomChef(), chef ? Role.CHEF_PROJET.name() : Role.MEMBRE.name(),
                    Integer.valueOf(p.idProjet()).equals(ouvert), chef ? p.codeInvitation() : null,
                    projets.nombreMembres(p.idProjet()), js.size(), avancements.projet(js)));
        }
        return vues;
    }

    /** Tout utilisateur connecté peut créer un projet : il en devient le chef. */
    @PostMapping
    public Map<String, Object> creer(@RequestBody ProjetForm f, HttpSession session) {
        Utilisateur u = acces.connecte(session);
        Projet p = valider(f);
        int id = projets.creer(p, u.idUtilisateur());
        acces.ouvrir(session, id);
        String code = projets.trouver(id).map(Projet::codeInvitation).orElse("");
        return Map.of("idProjet", id, "codeInvitation", code,
                "message", "Projet « " + p.titre() + " » créé. Envoyez le code " + code + " à vos membres.");
    }

    /** Rejoindre un projet avec le code reçu du chef : on en devient membre. */
    @PostMapping("/rejoindre")
    public Map<String, Object> rejoindre(@RequestBody CodeForm f, HttpSession session) {
        Utilisateur u = acces.connecte(session);
        String code = f.code() == null ? "" : f.code().trim().toUpperCase();
        if (code.isEmpty()) throw new IllegalArgumentException("Saisissez le code d'invitation.");
        if (!code.startsWith("PF-")) code = "PF-" + code;
        Projet p = projets.trouverParCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Aucun projet ne correspond à ce code."));
        if (p.idChef() == u.idUtilisateur()) {
            throw new IllegalArgumentException("Vous êtes déjà le chef du projet « " + p.titre() + " ».");
        }
        if (projets.estMembre(p.idProjet(), u.idUtilisateur())) {
            throw new IllegalArgumentException("Vous faites déjà partie du projet « " + p.titre() + " ».");
        }
        projets.ajouterMembre(p.idProjet(), u.idUtilisateur());
        acces.ouvrir(session, p.idProjet());
        return Map.of("idProjet", p.idProjet(), "message", "Vous avez rejoint le projet « " + p.titre() + " » en tant que membre.");
    }

    @PutMapping("/{id}/ouvrir")
    public Map<String, Object> ouvrir(@PathVariable int id, HttpSession session) {
        acces.ouvrir(session, id);
        Projet p = projets.trouver(id).orElseThrow(() -> new Erreurs.Introuvable("Projet introuvable."));
        return Map.of("idProjet", id, "message", "Projet « " + p.titre() + " » ouvert.");
    }

    @PutMapping("/{id}")
    public Map<String, Object> modifier(@PathVariable int id, @RequestBody ProjetForm f, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        acces.projetDuChef(chef, id);
        Projet p = valider(f);
        // R1 en cascade : chaque jalon doit rester avant la (nouvelle) fin du projet
        for (Jalon j : jalons.trouverParProjet(id)) {
            try {
                tacheService.verifierEcheances(j.dateEcheance(), j.dateEcheance(), p.dateFin());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(e.getMessage() + " (jalon « " + j.titre() + " »)");
            }
        }
        projets.modifier(id, p);
        return Map.of("idProjet", id, "message", "Projet modifié.");
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> supprimer(@PathVariable int id, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        Projet p = acces.projetDuChef(chef, id);
        int nb = jalons.trouverParProjet(id).size();
        if (nb > 0) {
            throw new IllegalArgumentException("Suppression impossible : le projet contient encore " + nb
                    + " jalon(s). Supprimez-les d'abord.");
        }
        projets.supprimer(id);
        session.removeAttribute(Acces.CLE_PROJET);
        return Map.of("message", "Projet « " + p.titre() + " » supprimé.");
    }

    private Projet valider(ProjetForm f) {
        if (f.titre() == null || f.titre().isBlank()) throw new IllegalArgumentException("Le titre est obligatoire.");
        if (f.dateDebut() == null || f.dateFin() == null) throw new IllegalArgumentException("Les dates de début et de fin sont obligatoires.");
        if (f.dateFin().isBefore(f.dateDebut())) throw new IllegalArgumentException("La date de fin doit être après la date de début.");
        return new Projet(0, f.titre().trim(), f.description() == null ? "" : f.description().trim(),
                f.dateDebut(), f.dateFin(), 0, null, null);
    }
}
