
package projectflow.controller;

import java.time.LocalDate;
import java.util.*;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import projectflow.model.*;
import projectflow.repository.JalonRepository;
import projectflow.repository.ProjetRepository;
import projectflow.repository.TacheRepository;
import projectflow.repository.UtilisateurRepository;
import projectflow.service.RoleService;
import projectflow.service.TacheService;
import projectflow.web.Acces;
import projectflow.web.Erreurs;

/**
 * API des tâches.
 *  GET    /api/taches                 tâches du projet ouvert (chef : toutes ; membre : les siennes)
 *  POST   /api/taches                 créer (chef)              -> R1 vérifiée par TacheService
 *  PUT    /api/taches/{id}            modifier (chef)           -> R1
 *  DELETE /api/taches/{id}            supprimer (chef)
 *  PATCH  /api/taches/{id}/statut     changer le statut (chef, ou membre sur SES tâches : RoleService)
 *  PUT    /api/taches/{id}/membres    affecter les membres (chef, relation N:M)
 */
@RestController
@RequestMapping("/api/taches")
public class TacheController {

    private static final Set<String> PRIORITES = Set.of("HAUTE", "MOYENNE", "BASSE");
    private static final Set<String> STATUTS = Set.of("A_FAIRE", "EN_COURS", "TERMINEE");

    /** Tâche telle qu'affichée dans la page (avec jalon, membres et retard calculé). */
    public record TacheVue(int idTache, String titre, String description, int poids, String priorite, String statut,
                           LocalDate dateEcheance, int idJalon, String jalon, List<Utilisateur> membres, boolean enRetard) { }

    public record TacheForm(String titre, String description, Integer poids, String priorite, String statut,
                            LocalDate dateEcheance, Integer idJalon) { }

    public record StatutForm(String statut) { }

    public record MembresForm(List<Integer> membres) { }

    private final TacheService tacheService;
    private final TacheRepository tacheRepository;
    private final JalonRepository jalonRepository;
    private final ProjetRepository projetRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final RoleService roleService;
    private final Acces acces;

    public TacheController(
            TacheService tacheService,
            TacheRepository tacheRepository,
            JalonRepository jalonRepository,
            ProjetRepository projetRepository,
            UtilisateurRepository utilisateurRepository,
            RoleService roleService,
            Acces acces) {
        this.tacheService = tacheService;
        this.tacheRepository = tacheRepository;
        this.jalonRepository = jalonRepository;
        this.projetRepository = projetRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.roleService = roleService;
        this.acces = acces;
    }

    // ------------------------------------------------------------------ lecture

    @GetMapping
    public List<TacheVue> afficherTaches(HttpSession session) {
        Projet p = acces.projetOuvert(session);
        Utilisateur u = acces.connecte(session);
        List<Tache> liste = u.estChef()
                ? tacheRepository.trouverParProjet(p.idProjet())
                : tacheRepository.trouverParMembre(u.idUtilisateur(), p.idProjet());

        Map<Integer, List<Utilisateur>> membres = utilisateurRepository.membresParTache();
        Map<Integer, String> titresJalons = new HashMap<>();
        List<TacheVue> vues = new ArrayList<>();
        for (Tache t : liste) {
            String jalon = titresJalons.computeIfAbsent(t.idJalon(),
                    id -> jalonRepository.trouver(id).map(Jalon::titre).orElse(""));
            vues.add(new TacheVue(t.idTache(), t.titre(), t.description(), t.poids(), t.priorite(), t.statut(),
                    t.dateEcheance(), t.idJalon(), jalon, membres.getOrDefault(t.idTache(), List.of()),
                    tacheService.estEnRetard(t.dateEcheance(), t.statut())));
        }
        return vues;
    }

    // ------------------------------------------------------------------ écriture

    @PostMapping
    public Map<String, Object> creer(@RequestBody TacheForm f, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        Tache t = valider(f, chef);
        int id = tacheRepository.creer(t);
        return Map.of("idTache", id, "message", "Tâche « " + t.titre() + " » ajoutée.");
    }

    @PutMapping("/{id}")
    public Map<String, Object> modifier(@PathVariable int id, @RequestBody TacheForm f, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        acces.tacheDuChef(chef, id);
        Tache t = valider(f, chef);
        tacheRepository.modifier(id, t);
        return Map.of("idTache", id, "message", "Tâche modifiée.");
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> supprimer(@PathVariable int id, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        Tache t = acces.tacheDuChef(chef, id);
        tacheRepository.supprimer(id);
        return Map.of("message", "Tâche « " + t.titre() + " » supprimée.");
    }

    @PatchMapping("/{id}/statut")
    public Map<String, Object> changerStatut(@PathVariable int id, @RequestBody StatutForm f, HttpSession session) {
        acces.projetOuvert(session);
        Utilisateur u = acces.connecte(session);
        if (f.statut() == null || !STATUTS.contains(f.statut())) throw new IllegalArgumentException("Statut invalide.");

        boolean estSaTache;
        if (u.estChef()) {
            acces.tacheDuChef(u, id);
            estSaTache = true;
        } else {
            tacheRepository.trouver(id).orElseThrow(() -> new Erreurs.Introuvable("Tâche introuvable."));
            estSaTache = tacheRepository.estAffectee(id, u.idUtilisateur());
        }
        if (!roleService.peutModifierTache(u.role(), estSaTache)) {
            throw new Erreurs.AccesRefuse("Vous ne pouvez modifier que vos propres tâches.");
        }
        tacheRepository.changerStatut(id, f.statut());
        return Map.of("message", "Statut mis à jour.");
    }

    @PutMapping("/{id}/membres")
    public Map<String, Object> affecterMembres(@PathVariable int id, @RequestBody MembresForm f, HttpSession session) {
        Utilisateur chef = acces.chef(session);
        acces.tacheDuChef(chef, id);
        Projet projet = acces.projetOuvert(session);
        List<Integer> ids = f.membres() == null ? List.of() : f.membres().stream().distinct().toList();
        Set<Integer> membresValides = new HashSet<>();
        for (Utilisateur m : utilisateurRepository.membresDuProjet(projet.idProjet())) membresValides.add(m.idUtilisateur());
        if (!membresValides.containsAll(ids)) throw new IllegalArgumentException("Seuls les membres de ce projet peuvent être affectés.");
        tacheRepository.remplacerMembres(id, ids);
        return Map.of("message", "Membres affectés mis à jour.");
    }

    // ------------------------------------------------------------------ méthode d'origine (Mariem)

    @PostMapping("/verifier-echeances")
    public ResponseEntity<Map<String, String>> verifierEcheances(
            @RequestParam LocalDate dateTache,
            @RequestParam LocalDate dateJalon,
            @RequestParam LocalDate dateFinProjet) {

        try {
            tacheService.verifierEcheances(
                dateTache, dateJalon, dateFinProjet
            );

            return ResponseEntity.ok(
                Map.of("message", "Les dates sont valides.")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                Map.of("message", e.getMessage())
            );
        }
    }

    // ------------------------------------------------------------------ contrôles

    /** Contrôles de saisie + R1 (TacheService.verifierEcheances) avant toute écriture en base. */
    private Tache valider(TacheForm f, Utilisateur chef) {
        if (f.titre() == null || f.titre().isBlank()) throw new IllegalArgumentException("Le titre est obligatoire.");
        if (f.poids() == null || f.poids() <= 0) throw new IllegalArgumentException("Le poids doit être un entier supérieur à 0.");
        if (f.priorite() == null || !PRIORITES.contains(f.priorite())) throw new IllegalArgumentException("Priorité invalide.");
        String statut = f.statut() == null ? "A_FAIRE" : f.statut();
        if (!STATUTS.contains(statut)) throw new IllegalArgumentException("Statut invalide.");
        if (f.idJalon() == null) throw new IllegalArgumentException("Choisissez un jalon.");

        Jalon jalon = acces.jalonDuChef(chef, f.idJalon());
        Projet projet = projetRepository.trouver(jalon.idProjet())
                .orElseThrow(() -> new Erreurs.Introuvable("Projet introuvable."));

        // R1 : échéance tâche <= échéance jalon <= fin du projet (service de Mariem)
        tacheService.verifierEcheances(f.dateEcheance(), jalon.dateEcheance(), projet.dateFin());

        return new Tache(0, f.titre().trim(), f.description() == null ? "" : f.description().trim(), f.poids(),
                f.priorite(), statut, f.dateEcheance(), jalon.idJalon());
    }
}
