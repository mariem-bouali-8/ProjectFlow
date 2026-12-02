package projectflow.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import projectflow.model.Utilisateur;

/**
 * Accès à la table utilisateur (et à la table de jointure affecter pour les membres d'une tâche).
 * Le rôle n'est plus stocké dans utilisateur : il dépend du projet (voir ProjetRepository.roleDans).
 */
@Repository
public class UtilisateurRepository {

    private static final String COLONNES = "u.id_utilisateur, u.nom, u.prenom, u.email";

    private final JdbcTemplate jdbc;

    public UtilisateurRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    static Utilisateur lire(ResultSet rs, int i) throws SQLException {
        return new Utilisateur(rs.getInt("id_utilisateur"), rs.getString("nom"), rs.getString("prenom"),
                rs.getString("email"), null);
    }

    /** Le mot de passe est comparé à son empreinte SHA-256 stockée en base. */
    public Optional<Utilisateur> authentifier(String email, String motDePasse) {
        List<Utilisateur> l = jdbc.query(
                "SELECT " + COLONNES + " FROM utilisateur u WHERE u.email = ? AND u.mot_de_passe = SHA2(?, 256)",
                UtilisateurRepository::lire, email, motDePasse);
        return l.stream().findFirst();
    }

    public boolean emailExiste(String email) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM utilisateur WHERE email = ?", Integer.class, email);
        return n != null && n > 0;
    }

    /** Inscription : le mot de passe est enregistré sous forme d'empreinte SHA-256 (jamais en clair). */
    public void creer(String nom, String prenom, String email, String motDePasse) {
        jdbc.update("INSERT INTO utilisateur (nom, prenom, email, mot_de_passe) VALUES (?, ?, ?, SHA2(?, 256))",
                nom, prenom, email, motDePasse);
    }

    /** Membres d'un projet (table participer), sans le chef. */
    public List<Utilisateur> membresDuProjet(int idProjet) {
        return jdbc.query("SELECT " + COLONNES + " FROM participer pa JOIN utilisateur u ON u.id_utilisateur = pa.id_utilisateur"
                + " WHERE pa.id_projet = ? ORDER BY u.prenom, u.nom", UtilisateurRepository::lire, idProjet);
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
