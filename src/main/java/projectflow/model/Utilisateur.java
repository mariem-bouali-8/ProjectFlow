package projectflow.model;

/** Utilisateur connecté ou affiché (jamais de mot de passe dans cet objet). */
public record Utilisateur(int idUtilisateur, String nom, String prenom, String email, Role role) {

    public boolean estChef() {
        return role == Role.CHEF_PROJET;
    }
}
