package projectflow.web;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Jalon;
import projectflow.model.Projet;
import projectflow.model.Tache;
import projectflow.model.Utilisateur;
import projectflow.repository.JalonRepository;
import projectflow.repository.ProjetRepository;
import projectflow.repository.TacheRepository;
import projectflow.service.RoleService;

/**
 * Contrôles d'accès communs à tous les contrôleurs :
 *  - qui est connecté (session) ?
 *  - a-t-il le profil demandé (RoleService de Mariem) ?
 *  - le projet / jalon / tâche appartient-il bien à ce chef de projet ?
 */
@Component
public class Acces {

    public static final String CLE_SESSION = "utilisateur";

    private final RoleService roleService;
    private final ProjetRepository projets;
    private final JalonRepository jalons;
    private final TacheRepository taches;

    public Acces(RoleService roleService, ProjetRepository projets, JalonRepository jalons, TacheRepository taches) {
        this.roleService = roleService;
        this.projets = projets;
        this.jalons = jalons;
        this.taches = taches;
    }

    /** Utilisateur connecté, sinon erreur 401. */
    public Utilisateur connecte(HttpSession session) {
        if (session.getAttribute(CLE_SESSION) instanceof Utilisateur u) return u;
        throw new Erreurs.NonConnecte("Veuillez vous connecter.");
    }

    /** Chef de projet obligatoire, sinon erreur 403. */
    public Utilisateur chef(HttpSession session) {
        Utilisateur u = connecte(session);
        if (!roleService.peutGererProjet(u.role())) {
            throw new Erreurs.AccesRefuse("Action réservée au chef de projet.");
        }
        return u;
    }

    public Projet projetDuChef(Utilisateur chef, int idProjet) {
        Projet p = projets.trouver(idProjet).orElseThrow(() -> new Erreurs.Introuvable("Projet introuvable."));
        if (p.idChef() != chef.idUtilisateur()) throw new Erreurs.AccesRefuse("Ce projet n'est pas le vôtre.");
        return p;
    }

    public Jalon jalonDuChef(Utilisateur chef, int idJalon) {
        Jalon j = jalons.trouver(idJalon).orElseThrow(() -> new Erreurs.Introuvable("Jalon introuvable."));
        projetDuChef(chef, j.idProjet());
        return j;
    }

    public Tache tacheDuChef(Utilisateur chef, int idTache) {
        Tache t = taches.trouver(idTache).orElseThrow(() -> new Erreurs.Introuvable("Tâche introuvable."));
        jalonDuChef(chef, t.idJalon());
        return t;
    }
}
