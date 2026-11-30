
package projectflow.service;

import org.springframework.stereotype.Service;
import projectflow.model.Role;

@Service
public class RoleService {

    // Vérifier si l'utilisateur peut gérer le projet
    public boolean peutGererProjet(Role role) {
        return role == Role.CHEF_PROJET;
    }

    // Vérifier si l'utilisateur peut modifier une tâche
    public boolean peutModifierTache(Role role, boolean estSaPropreTache) {
        return role == Role.CHEF_PROJET
                || (role == Role.MEMBRE && estSaPropreTache);
    }

    // Vérifier si l'utilisateur peut valider un livrable
    public boolean peutValiderLivrable(Role role) {
        return role == Role.CHEF_PROJET;
    }

    // Vérifier si l'utilisateur peut soumettre un livrable
    // (spécification : le chef de projet ET les membres peuvent déposer)
    public boolean peutSoumettreLivrable(Role role) {
        return role == Role.CHEF_PROJET || role == Role.MEMBRE;
    }
}
