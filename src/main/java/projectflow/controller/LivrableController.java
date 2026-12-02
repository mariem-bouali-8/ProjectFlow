package projectflow.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Jalon;
import projectflow.model.Livrable;
import projectflow.model.Projet;
import projectflow.model.Utilisateur;
import projectflow.repository.JalonRepository;
import projectflow.repository.LivrableRepository;
import projectflow.repository.TacheRepository;
import projectflow.service.LivrableService;
import projectflow.service.RoleService;
import projectflow.web.Acces;
import projectflow.web.Erreurs;

/**
 * API des livrables.
 *  GET   /api/livrables                 livrables du projet ouvert
 *  POST  /api/livrables                 déposer un fichier (RoleService.peutSoumettreLivrable)
 *  GET   /api/livrables/{id}/fichier    télécharger le fichier
 *  PATCH /api/livrables/{id}/valider    valider (chef) -> R3 : toutes les tâches du jalon terminées
 *  PATCH /api/livrables/{id}/rejeter    rejeter (chef) -> R3 : motif obligatoire
 */
@RestController
@RequestMapping("/api/livrables")
public class LivrableController {

    public record LivrableVue(int idLivrable, String nom, String cheminFichier, LocalDate dateDepot, String statut,
                              String motifRejet, int idJalon, String jalon, int idUtilisateur, String nomDeposant) { }

    public record RejetForm(String motif) { }

    private final LivrableRepository livrables;
    private final JalonRepository jalons;
    private final TacheRepository taches;
    private final LivrableService livrableService;
    private final RoleService roleService;
    private final Acces acces;
    private final Path dossier;

    public LivrableController(LivrableRepository livrables, JalonRepository jalons, TacheRepository taches,
                              LivrableService livrableService, RoleService roleService, Acces acces,
                              @Value("${projectflow.dossier-livrables:livrables}") String dossier) {
        this.livrables = livrables;
        this.jalons = jalons;
        this.taches = taches;
        this.livrableService = livrableService;
        this.roleService = roleService;
        this.acces = acces;
        this.dossier = Paths.get(dossier);
    }

    @GetMapping
    public List<LivrableVue> lister(HttpSession session) {
        return visibles(session).stream().map(this::vue).toList();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> deposer(@RequestParam int idJalon,
                                       @RequestParam(required = false) String nom,
                                       @RequestParam MultipartFile fichier,
                                       HttpSession session) throws IOException {
        Projet projet = acces.projetOuvert(session);
        Utilisateur u = acces.connecte(session);
        if (!roleService.peutSoumettreLivrable(u.role())) {
            throw new Erreurs.AccesRefuse("Votre profil ne permet pas de déposer un livrable.");
        }
        Jalon j;
        if (u.estChef()) {
            j = acces.jalonDuChef(u, idJalon); // le chef dépose dans les jalons de son projet
        } else {
            j = jalons.trouver(idJalon).orElseThrow(() -> new Erreurs.Introuvable("Jalon introuvable."));
            boolean aUneTache = taches.trouverParMembre(u.idUtilisateur(), projet.idProjet()).stream().anyMatch(t -> t.idJalon() == idJalon);
            if (!aUneTache) throw new Erreurs.AccesRefuse("Vous n'avez aucune tâche dans ce jalon.");
        }
        if (fichier == null || fichier.isEmpty()) throw new IllegalArgumentException("Choisissez un fichier.");

        String original = nettoyer(fichier.getOriginalFilename());
        String nomAffiche = (nom == null || nom.isBlank()) ? original : nom.trim();

        // Enregistre le fichier dans livrables/jalon<id>/<horodatage>_<nom>
        Path cible = dossier.resolve("jalon" + j.idJalon()).resolve(System.currentTimeMillis() + "_" + original);
        Files.createDirectories(cible.getParent());
        fichier.transferTo(cible.toAbsolutePath());
        String chemin = cible.toString().replace('\\', '/'); // ex. livrables/jalon3/1764512345_rapport.pdf

        int id = livrables.creer(nomAffiche, chemin, idJalon, u.idUtilisateur());
        return Map.of("idLivrable", id, "message", "Livrable déposé : il est en attente de validation.");
    }

    @GetMapping("/{id}/fichier")
    public ResponseEntity<Resource> telecharger(@PathVariable int id, HttpSession session) {
        Livrable l = visibles(session).stream().filter(x -> x.idLivrable() == id).findFirst()
                .orElseThrow(() -> new Erreurs.Introuvable("Livrable introuvable."));
        Path p = Paths.get(l.cheminFichier());
        if (!Files.isRegularFile(p)) {
            throw new Erreurs.Introuvable("Le fichier « " + l.nom() + " » n'est pas présent sur ce serveur.");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(p.getFileName().toString()).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new PathResource(p));
    }

    @PatchMapping("/{id}/valider")
    public Map<String, Object> valider(@PathVariable int id, HttpSession session) {
        Utilisateur chef = verifierValideur(session);
        Livrable l = livrableDuChef(chef, id);
        // R3 : validation possible seulement si toutes les tâches du jalon sont terminées (service de Mariem)
        livrableService.verifierValidationLivrable(taches.nombre(l.idJalon()), taches.nombreTerminees(l.idJalon()));
        livrables.changerStatut(id, "VALIDE", null);
        return Map.of("message", "Livrable « " + l.nom() + " » validé.");
    }

    @PatchMapping("/{id}/rejeter")
    public Map<String, Object> rejeter(@PathVariable int id, @RequestBody RejetForm f, HttpSession session) {
        Utilisateur chef = verifierValideur(session);
        Livrable l = livrableDuChef(chef, id);
        // R3 : un rejet exige un motif (service de Mariem)
        livrableService.verifierMotifRejet(f.motif());
        livrables.changerStatut(id, "REJETE", f.motif().trim());
        return Map.of("message", "Livrable « " + l.nom() + " » rejeté.");
    }

    // ------------------------------------------------------------------ utilitaires

    private Utilisateur verifierValideur(HttpSession session) {
        acces.projetOuvert(session);
        Utilisateur u = acces.connecte(session);
        if (!roleService.peutValiderLivrable(u.role())) {
            throw new Erreurs.AccesRefuse("Seul le chef de projet peut valider ou rejeter un livrable.");
        }
        return u;
    }

    private Livrable livrableDuChef(Utilisateur chef, int id) {
        Livrable l = livrables.trouver(id).orElseThrow(() -> new Erreurs.Introuvable("Livrable introuvable."));
        acces.jalonDuChef(chef, l.idJalon());
        return l;
    }

    private List<Livrable> visibles(HttpSession session) {
        Projet p = acces.projetOuvert(session);
        Utilisateur u = acces.connecte(session);
        return u.estChef() ? livrables.trouverParProjet(p.idProjet()) : livrables.trouverPourMembre(u.idUtilisateur(), p.idProjet());
    }

    private LivrableVue vue(Livrable l) {
        String jalon = jalons.trouver(l.idJalon()).map(Jalon::titre).orElse("");
        return new LivrableVue(l.idLivrable(), l.nom(), l.cheminFichier(), l.dateDepot(), l.statut(), l.motifRejet(),
                l.idJalon(), jalon, l.idUtilisateur(), l.nomDeposant());
    }

    /** Garde seulement le nom du fichier, sans caractères dangereux. */
    private static String nettoyer(String nom) {
        String n = nom == null ? "fichier" : Paths.get(nom).getFileName().toString();
        n = n.replaceAll("[^A-Za-z0-9._-]", "_");
        return n.isBlank() ? "fichier" : n;
    }
}
