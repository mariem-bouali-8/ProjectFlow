package projectflow.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Jalon;
import projectflow.model.Projet;
import projectflow.model.Utilisateur;
import projectflow.repository.JalonRepository;
import projectflow.repository.ProjetRepository;
import projectflow.service.TacheService;
import projectflow.web.Acces;
import projectflow.web.Avancements;

/**
 * API des projets.
 *  GET    /api/projets         projets visibles (chef : les siens ; membre : ceux où il a une tâche) + avancement (R2)
 *  POST   /api/projets         créer (chef)
 *  PUT    /api/projets/{id}    modifier (chef) -> la fin du projet ne peut pas passer avant un jalon (R1)
 *  DELETE /api/projets/{id}    supprimer (chef, seulement s'il n'a plus de jalon)
 */
@RestController
@RequestMapping("/api/projets")
public class ProjetController {

    public record ProjetVue(int idProjet, String titre, String description, LocalDate dateDebut, LocalDate dateFin,
                            int idChef, String nomChef, int nbJalons, int avancement) { }

    public record ProjetForm(String titre, String description, LocalDate dateDebut, LocalDate dateFin) { }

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
        List<Projet> liste = u.estChef()
                ? projets.trouverParChef(u.idUtilisateur())
                : projets.trouverParMembre(u.idUtilisateur());
        List<ProjetVue> vues = new ArrayList<>();
        for (Projet p : liste) {
            List<Jalon> js = jalons.trouverParProjet(p.idProjet());
            vues.add(new ProjetVue(p.idProjet(), p.titre(), p.description(), p.dateDebut(), p.dateFin(),
                    p.idChef(), p.nomChef(), js.size(), avancements.projet(js)));
        }
        return vues;
    }

    @PostMapping
    public Map<String, Object> creer(@RequestBody ProjetForm f, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        Projet p = valider(f);
        int id = projets.creer(p, chef.idUtilisateur());
        return Map.of("idProjet", id, "message", "Projet « " + p.titre() + " » créé.");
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
        return Map.of("message", "Projet « " + p.titre() + " » supprimé.");
    }

    private Projet valider(ProjetForm f) {
        if (f.titre() == null || f.titre().isBlank()) throw new IllegalArgumentException("Le titre est obligatoire.");
        if (f.dateDebut() == null || f.dateFin() == null) throw new IllegalArgumentException("Les dates de début et de fin sont obligatoires.");
        if (f.dateFin().isBefore(f.dateDebut())) throw new IllegalArgumentException("La date de fin doit être après la date de début.");
        return new Projet(0, f.titre().trim(), f.description() == null ? "" : f.description().trim(),
                f.dateDebut(), f.dateFin(), 0, null);
    }
}
