package projectflow.repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import projectflow.model.Projet;

/** Accès à la table projet. */
@Repository
public class ProjetRepository {

    private static final String SELECT =
            "SELECT p.*, CONCAT(u.prenom, ' ', u.nom) AS nom_chef"
                    + " FROM projet p JOIN utilisateur u ON u.id_utilisateur = p.id_utilisateur";

    private final JdbcTemplate jdbc;

    public ProjetRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static Projet lire(ResultSet rs, int i) throws SQLException {
        return new Projet(rs.getInt("id_projet"), rs.getString("titre"), rs.getString("description"),
                rs.getObject("date_debut", LocalDate.class), rs.getObject("date_fin", LocalDate.class),
                rs.getInt("id_utilisateur"), rs.getString("nom_chef"));
    }

    public Optional<Projet> trouver(int idProjet) {
        return jdbc.query(SELECT + " WHERE p.id_projet = ?", ProjetRepository::lire, idProjet).stream().findFirst();
    }

    /** Projets dont l'utilisateur est le chef. */
    public List<Projet> trouverParChef(int idUtilisateur) {
        return jdbc.query(SELECT + " WHERE p.id_utilisateur = ? ORDER BY p.date_debut", ProjetRepository::lire, idUtilisateur);
    }

    /** Projets où l'utilisateur a au moins une tâche affectée. */
    public List<Projet> trouverParMembre(int idUtilisateur) {
        return jdbc.query(SELECT + " WHERE p.id_projet IN ("
                        + " SELECT j.id_projet FROM jalon j JOIN tache t ON t.id_jalon = j.id_jalon"
                        + " JOIN affecter a ON a.id_tache = t.id_tache WHERE a.id_utilisateur = ?)"
                        + " ORDER BY p.date_debut",
                ProjetRepository::lire, idUtilisateur);
    }

    public int creer(Projet p, int idChef) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO projet (titre, description, date_debut, date_fin, id_utilisateur) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, p.titre());
            ps.setString(2, p.description());
            ps.setDate(3, Date.valueOf(p.dateDebut()));
            ps.setDate(4, Date.valueOf(p.dateFin()));
            ps.setInt(5, idChef);
            return ps;
        }, cle);
        return cle.getKey().intValue();
    }

    public void modifier(int idProjet, Projet p) {
        jdbc.update("UPDATE projet SET titre = ?, description = ?, date_debut = ?, date_fin = ? WHERE id_projet = ?",
                p.titre(), p.description(), p.dateDebut(), p.dateFin(), idProjet);
    }

    public void supprimer(int idProjet) {
        jdbc.update("DELETE FROM projet WHERE id_projet = ?", idProjet);
    }
}
