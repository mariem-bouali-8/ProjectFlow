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

import projectflow.model.Livrable;

/** Accès à la table livrable. */
@Repository
public class LivrableRepository {

    private static final String SELECT =
            "SELECT l.*, CONCAT(u.prenom, ' ', u.nom) AS nom_deposant"
                    + " FROM livrable l JOIN utilisateur u ON u.id_utilisateur = l.id_utilisateur";

    private final JdbcTemplate jdbc;

    public LivrableRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static Livrable lire(ResultSet rs, int i) throws SQLException {
        return new Livrable(rs.getInt("id_livrable"), rs.getString("nom"), rs.getString("chemin_fichier"),
                rs.getObject("date_depot", LocalDate.class), rs.getString("statut"), rs.getString("motif_rejet"),
                rs.getInt("id_jalon"), rs.getInt("id_utilisateur"), rs.getString("nom_deposant"));
    }

    public Optional<Livrable> trouver(int idLivrable) {
        return jdbc.query(SELECT + " WHERE l.id_livrable = ?", LivrableRepository::lire, idLivrable).stream().findFirst();
    }

    public List<Livrable> trouverParJalon(int idJalon) {
        return jdbc.query(SELECT + " WHERE l.id_jalon = ? ORDER BY l.date_depot DESC", LivrableRepository::lire, idJalon);
    }

    /** Tous les livrables d'un projet (vue du chef de ce projet). */
    public List<Livrable> trouverParProjet(int idProjet) {
        return jdbc.query(SELECT + " JOIN jalon j ON j.id_jalon = l.id_jalon"
                + " WHERE j.id_projet = ? ORDER BY l.date_depot DESC", LivrableRepository::lire, idProjet);
    }

    /** Livrables d'un projet visibles par un membre : ceux qu'il a déposés + ceux des jalons où il a une tâche. */
    public List<Livrable> trouverPourMembre(int idUtilisateur, int idProjet) {
        return jdbc.query(SELECT + " JOIN jalon j ON j.id_jalon = l.id_jalon WHERE j.id_projet = ?"
                        + " AND (l.id_utilisateur = ? OR l.id_jalon IN ("
                        + " SELECT t.id_jalon FROM tache t JOIN affecter a ON a.id_tache = t.id_tache"
                        + " WHERE a.id_utilisateur = ?)) ORDER BY l.date_depot DESC",
                LivrableRepository::lire, idProjet, idUtilisateur, idUtilisateur);
    }

    public int creer(String nom, String chemin, int idJalon, int idUtilisateur) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO livrable (nom, chemin_fichier, date_depot, statut, id_jalon, id_utilisateur)"
                            + " VALUES (?, ?, ?, 'EN_ATTENTE', ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, nom);
            ps.setString(2, chemin);
            ps.setDate(3, Date.valueOf(LocalDate.now()));
            ps.setInt(4, idJalon);
            ps.setInt(5, idUtilisateur);
            return ps;
        }, cle);
        return cle.getKey().intValue();
    }

    public void changerStatut(int idLivrable, String statut, String motifRejet) {
        jdbc.update("UPDATE livrable SET statut = ?, motif_rejet = ? WHERE id_livrable = ?", statut, motifRejet, idLivrable);
    }
}
