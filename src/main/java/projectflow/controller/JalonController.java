package projectflow.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Jalon;
import projectflow.model.Projet;
import projectflow.model.Tache;
import projectflow.model.Utilisateur;
import projectflow.repository.JalonRepository;
import projectflow.repository.LivrableRepository;
import projectflow.repository.ProjetRepository;
import projectflow.repository.TacheRepository;
import projectflow.service.TacheService;
import projectflow.web.Acces;
import projectflow.web.Avancements;

/**
 * API des jalons.
 *  GET    /api/jalons         jalons visibles + avancement (R2)
 *  POST   /api/jalons         créer (chef)    -> échéance <= fin du projet (R1)
 *  PUT    /api/jalons/{id}    modifier (chef) -> tâches <= jalon <= fin du projet (R1)
 *  DELETE /api/jalons/{id}    supprimer (chef, seulement s'il est vide)
 */
@RestController
@RequestMapping("/api/jalons")
public class JalonController {

    public record JalonVue(int idJalon, String titre, String description, LocalDate dateEcheance, int idProjet,
                           String projet, int nbTaches, int nbTerminees, int avancement) { }

    public record JalonForm(String titre, String description, LocalDate dateEcheance, Integer idProjet) { }

    private final JalonRepository jalons;
    private final ProjetRepository projets;
    private final TacheRepository taches;
    private final LivrableRepository livrables;
    private final TacheService tacheService;
    private final Avancements avancements;
    private final Acces acces;

    public JalonController(JalonRepository jalons, ProjetRepository projets, TacheRepository taches,
                           LivrableRepository livrables, TacheService tacheService,
                           Avancements avancements, Acces acces) {
        this.jalons = jalons;
        this.projets = projets;
        this.taches = taches;
        this.livrables = livrables;
        this.tacheService = tacheService;
        this.avancements = avancements;
        this.acces = acces;
    }

    @GetMapping
    public List<JalonVue> lister(HttpSession session) {
        Utilisateur u = acces.connecte(session);
        List<Projet> liste = u.estChef()
                ? projets.trouverParChef(u.idUtilisateur())
                : projets.trouverParMembre(u.idUtilisateur());
        List<JalonVue> vues = new ArrayList<>();
        for (Projet p : liste) {
            for (Jalon j : jalons.trouverParProjet(p.idProjet())) {
                vues.add(new JalonVue(j.idJalon(), j.titre(), j.description(), j.dateEcheance(), p.idProjet(),
                        p.titre(), taches.nombre(j.idJalon()), taches.nombreTerminees(j.idJalon()),
                        avancements.jalon(j.idJalon())));
            }
        }
        return vues;
    }

    @PostMapping
    public Map<String, Object> creer(@RequestBody JalonForm f, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        if (f.idProjet() == null) throw new IllegalArgumentException("Choisissez un projet.");
        Projet p = acces.projetDuChef(chef, f.idProjet());
        Jalon j = valider(f, p);
        int id = jalons.creer(j);
        return Map.of("idJalon", id, "message", "Jalon « " + j.titre() + " » créé.");
    }

    @PutMapping("/{id}")
    public Map<String, Object> modifier(@PathVariable int id, @RequestBody JalonForm f, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        Jalon ancien = acces.jalonDuChef(chef, id);
        Projet p = projets.trouver(ancien.idProjet()).orElseThrow();
        Jalon j = valider(f, p);
        // R1 en cascade : les tâches du jalon doivent rester avant sa nouvelle échéance
        for (Tache t : taches.trouverParJalon(id)) {
            try {
                tacheService.verifierEcheances(t.dateEcheance(), j.dateEcheance(), p.dateFin());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(e.getMessage() + " (tâche « " + t.titre() + " »)");
            }
        }
        jalons.modifier(id, j);
        return Map.of("idJalon", id, "message", "Jalon modifié.");
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> supprimer(@PathVariable int id, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        Jalon j = acces.jalonDuChef(chef, id);
        int nbTaches = taches.nombre(id);
        int nbLivrables = livrables.trouverParJalon(id).size();
        if (nbTaches > 0 || nbLivrables > 0) {
            throw new IllegalArgumentException("Suppression impossible : le jalon contient encore "
                    + nbTaches + " tâche(s) et " + nbLivrables + " livrable(s).");
        }
        jalons.supprimer(id);
        return Map.of("message", "Jalon « " + j.titre() + " » supprimé.");
    }

    private Jalon valider(JalonForm f, Projet p) {
        if (f.titre() == null || f.titre().isBlank()) throw new IllegalArgumentException("Le titre est obligatoire.");
        if (f.dateEcheance() == null) throw new IllegalArgumentException("L'échéance du jalon est obligatoire.");
        if (f.dateEcheance().isBefore(p.dateDebut())) {
            throw new IllegalArgumentException("L'échéance du jalon ne peut pas être avant le début du projet.");
        }
        // R1 : échéance du jalon <= fin du projet (service de Mariem)
        tacheService.verifierEcheances(f.dateEcheance(), f.dateEcheance(), p.dateFin());
        return new Jalon(0, f.titre().trim(), f.description() == null ? "" : f.description().trim(),
                f.dateEcheance(), p.idProjet());
    }
}
