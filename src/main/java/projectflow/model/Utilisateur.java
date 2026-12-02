package projectflow.model;

/**
 * Utilisateur connecté ou affiché (jamais de mot de passe dans cet objet).
 * role = son rôle dans le projet ouvert (CHEF_PROJET ou MEMBRE), null s'il n'a ouvert aucun projet :
 * une même personne peut être chef d'un projet et membre d'un autre.
 */
public record Utilisateur(int idUtilisateur, String nom, String prenom, String email, Role role) {

    public boolean estChef() {
        return role == Role.CHEF_PROJET;
    }
}
