package projectflow.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import projectflow.model.Role;
import projectflow.model.Utilisateur;

/** Accès à la table utilisateur (et à la table de jointure affecter pour les membres d'une tâche). */
@Repository
public class UtilisateurRepository {

    private static final String COLONNES = "u.id_utilisateur, u.nom, u.prenom, u.email, u.role";

    private final JdbcTemplate jdbc;

    public UtilisateurRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    static Utilisateur lire(ResultSet rs, int i) throws SQLException {
        return new Utilisateur(rs.getInt("id_utilisateur"), rs.getString("nom"), rs.getString("prenom"),
                rs.getString("email"), Role.valueOf(rs.getString("role")));
    }

    /** Le mot de passe est comparé à son empreinte SHA-256 stockée en base. */
    public Optional<Utilisateur> authentifier(String email, String motDePasse) {
        List<Utilisateur> l = jdbc.query(
                "SELECT " + COLONNES + " FROM utilisateur u WHERE u.email = ? AND u.mot_de_passe = SHA2(?, 256)",
                UtilisateurRepository::lire, email, motDePasse);
        return l.stream().findFirst();
    }

    public List<Utilisateur> trouverParRole(Role role) {
        return jdbc.query("SELECT " + COLONNES + " FROM utilisateur u WHERE u.role = ? ORDER BY u.prenom, u.nom",
                UtilisateurRepository::lire, role.name());
    }

    /** Membres de chaque tâche : idTache -> liste des utilisateurs affectés (table affecter). */
    public Map<Integer, List<Utilisateur>> membresParTache() {
        Map<Integer, List<Utilisateur>> res = new HashMap<>();
        jdbc.query("SELECT a.id_tache, " + COLONNES
                        + " FROM affecter a JOIN utilisateur u ON u.id_utilisateur = a.id_utilisateur"
                        + " ORDER BY u.prenom, u.nom",
                rs -> {
                    res.computeIfAbsent(rs.getInt("id_tache"), k -> new ArrayList<>()).add(lire(rs, 0));
                });
        return res;
    }
}
