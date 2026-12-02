package projectflow.repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import projectflow.model.Tache;

/** Accès à la table tache (et à la table de jointure affecter). */
@Repository
public class TacheRepository {

    private final JdbcTemplate jdbcTemplate;

    public TacheRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ---- Méthode d'origine (Mariem)
    public List<Map<String, Object>> trouverToutesLesTaches() {

        String sql = "SELECT * FROM tache";

        return jdbcTemplate.queryForList(sql);
    }

    // ---- Lecture

    private static Tache lire(ResultSet rs, int i) throws SQLException {
        return new Tache(rs.getInt("id_tache"), rs.getString("titre"), rs.getString("description"),
                rs.getInt("poids"), rs.getString("priorite"), rs.getString("statut"),
                rs.getObject("date_echeance", LocalDate.class), rs.getInt("id_jalon"));
    }

    public Optional<Tache> trouver(int idTache) {
        return jdbcTemplate.query("SELECT * FROM tache WHERE id_tache = ?", TacheRepository::lire, idTache)
                .stream().findFirst();
    }

    /** Toutes les tâches d'un projet (vue du chef de ce projet). */
    public List<Tache> trouverParProjet(int idProjet) {
        return jdbcTemplate.query("SELECT t.* FROM tache t JOIN jalon j ON j.id_jalon = t.id_jalon"
                        + " WHERE j.id_projet = ? ORDER BY t.date_echeance",
                TacheRepository::lire, idProjet);
    }

    /** Tâches d'un projet affectées à un membre. */
    public List<Tache> trouverParMembre(int idUtilisateur, int idProjet) {
        return jdbcTemplate.query("SELECT t.* FROM tache t JOIN affecter a ON a.id_tache = t.id_tache"
                        + " JOIN jalon j ON j.id_jalon = t.id_jalon"
                        + " WHERE a.id_utilisateur = ? AND j.id_projet = ? ORDER BY t.date_echeance",
                TacheRepository::lire, idUtilisateur, idProjet);
    }

    public List<Tache> trouverParJalon(int idJalon) {
        return jdbcTemplate.query("SELECT * FROM tache WHERE id_jalon = ? ORDER BY date_echeance",
                TacheRepository::lire, idJalon);
    }

    public boolean estAffectee(int idTache, int idUtilisateur) {
        Integer n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM affecter WHERE id_tache = ? AND id_utilisateur = ?",
                Integer.class, idTache, idUtilisateur);
        return n != null && n > 0;
    }

    // ---- Sommes pour l'avancement (R2) et la validation des livrables (R3)

    public int sommePoids(int idJalon) {
        Integer s = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(poids), 0) FROM tache WHERE id_jalon = ?", Integer.class, idJalon);
        return s == null ? 0 : s;
    }

    public int sommePoidsTerminees(int idJalon) {
        Integer s = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(poids), 0) FROM tache WHERE id_jalon = ? AND statut = 'TERMINEE'",
                Integer.class, idJalon);
        return s == null ? 0 : s;
    }

    public int nombre(int idJalon) {
        Integer n = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tache WHERE id_jalon = ?", Integer.class, idJalon);
        return n == null ? 0 : n;
    }

    public int nombreTerminees(int idJalon) {
        Integer n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tache WHERE id_jalon = ? AND statut = 'TERMINEE'", Integer.class, idJalon);
        return n == null ? 0 : n;
    }

    // ---- Écriture

    public int creer(Tache t) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO tache (titre, description, poids, priorite, statut, date_echeance, id_jalon)"
                            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.titre());
            ps.setString(2, t.description());
            ps.setInt(3, t.poids());
            ps.setString(4, t.priorite());
            ps.setString(5, t.statut());
            ps.setDate(6, Date.valueOf(t.dateEcheance()));
            ps.setInt(7, t.idJalon());
            return ps;
        }, cle);
        return cle.getKey().intValue();
    }

    public void modifier(int idTache, Tache t) {
        jdbcTemplate.update("UPDATE tache SET titre = ?, description = ?, poids = ?, priorite = ?, statut = ?,"
                        + " date_echeance = ?, id_jalon = ? WHERE id_tache = ?",
                t.titre(), t.description(), t.poids(), t.priorite(), t.statut(), t.dateEcheance(), t.idJalon(), idTache);
    }

    public void changerStatut(int idTache, String statut) {
        jdbcTemplate.update("UPDATE tache SET statut = ? WHERE id_tache = ?", statut, idTache);
    }

    public void supprimer(int idTache) {
        jdbcTemplate.update("DELETE FROM tache WHERE id_tache = ?", idTache);
    }

    /** Remplace les membres affectés à la tâche (relation N:M). */
    public void remplacerMembres(int idTache, List<Integer> idsMembres) {
        jdbcTemplate.update("DELETE FROM affecter WHERE id_tache = ?", idTache);
        for (Integer id : idsMembres) {
            jdbcTemplate.update("INSERT INTO affecter (id_tache, id_utilisateur) VALUES (?, ?)", idTache, id);
        }
    }
}
