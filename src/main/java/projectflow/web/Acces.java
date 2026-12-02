package projectflow.web;

import java.util.Optional;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpSession;
import projectflow.model.Jalon;
import projectflow.model.Projet;
import projectflow.model.Role;
import projectflow.model.Tache;
import projectflow.model.Utilisateur;
import projectflow.repository.JalonRepository;
import projectflow.repository.ProjetRepository;
import projectflow.repository.TacheRepository;
import projectflow.service.RoleService;

/**
 * Contrôles d'accès communs à tous les contrôleurs.
 *
 * Le rôle dépend du projet : la session garde l'utilisateur connecté ET le projet qu'il a ouvert.
 * Dans ce projet, il est CHEF_PROJET s'il l'a créé, MEMBRE s'il l'a rejoint avec le code d'invitation.
 * La même personne peut donc être chef du projet 1 et membre du projet 2.
 */
@Component
public class Acces {

    public static final String CLE_SESSION = "utilisateur";
    public static final String CLE_PROJET = "projet";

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

    /** Utilisateur connecté, avec son rôle dans le projet ouvert (null si aucun projet ouvert). Sinon 401. */
    public Utilisateur connecte(HttpSession session) {
        if (!(session.getAttribute(CLE_SESSION) instanceof Utilisateur u)) {
            throw new Erreurs.NonConnecte("Veuillez vous connecter.");
        }
        Role role = null;
        if (session.getAttribute(CLE_PROJET) instanceof Integer idProjet) {
            Optional<Role> r = projets.roleDans(idProjet, u.idUtilisateur());
            if (r.isPresent()) role = r.get();
            else session.removeAttribute(CLE_PROJET); // projet supprimé ou plus accessible
        }
        return new Utilisateur(u.idUtilisateur(), u.nom(), u.prenom(), u.email(), role);
    }

    /** Projet ouvert dans la session (l'utilisateur en fait forcément partie). */
    public Projet projetOuvert(HttpSession session) {
        Utilisateur u = connecte(session);
        if (u.role() == null || !(session.getAttribute(CLE_PROJET) instanceof Integer idProjet)) {
            throw new IllegalArgumentException("Créez un projet ou rejoignez-en un avec un code d'invitation.");
        }
        return projets.trouver(idProjet).orElseThrow(() -> new Erreurs.Introuvable("Projet introuvable."));
    }

    /** Ouvre un projet : l'utilisateur doit en être le chef ou un membre. */
    public void ouvrir(HttpSession session, int idProjet) {
        Utilisateur u = connecte(session);
        if (projets.roleDans(idProjet, u.idUtilisateur()).isEmpty()) {
            throw new Erreurs.AccesRefuse("Vous ne faites pas partie de ce projet.");
        }
        session.setAttribute(CLE_PROJET, idProjet);
    }

    /** Chef du projet ouvert obligatoire, sinon erreur 403. */
    public Utilisateur chef(HttpSession session) {
        projetOuvert(session);
        Utilisateur u = connecte(session);
        if (!roleService.peutGererProjet(u.role())) {
            throw new Erreurs.AccesRefuse("Action réservée au chef de ce projet.");
        }
        return u;
    }

    public Projet projetDuChef(Utilisateur chef, int idProjet) {
        Projet p = projets.trouver(idProjet).orElseThrow(() -> new Erreurs.Introuvable("Projet introuvable."));
        if (p.idChef() != chef.idUtilisateur()) throw new Erreurs.AccesRefuse("Vous n'êtes pas le chef de ce projet.");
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
