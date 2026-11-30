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

import projectflow.model.Jalon;

/** Accès à la table jalon. */
@Repository
public class JalonRepository {

    private final JdbcTemplate jdbc;

    public JalonRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static Jalon lire(ResultSet rs, int i) throws SQLException {
        return new Jalon(rs.getInt("id_jalon"), rs.getString("titre"), rs.getString("description"),
                rs.getObject("date_echeance", LocalDate.class), rs.getInt("id_projet"));
    }

    public Optional<Jalon> trouver(int idJalon) {
        return jdbc.query("SELECT * FROM jalon WHERE id_jalon = ?", JalonRepository::lire, idJalon).stream().findFirst();
    }

    public List<Jalon> trouverParProjet(int idProjet) {
        return jdbc.query("SELECT * FROM jalon WHERE id_projet = ? ORDER BY date_echeance", JalonRepository::lire, idProjet);
    }

    public int creer(Jalon j) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO jalon (titre, description, date_echeance, id_projet) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, j.titre());
            ps.setString(2, j.description());
            ps.setDate(3, Date.valueOf(j.dateEcheance()));
            ps.setInt(4, j.idProjet());
            return ps;
        }, cle);
        return cle.getKey().intValue();
    }

    public void modifier(int idJalon, Jalon j) {
        jdbc.update("UPDATE jalon SET titre = ?, description = ?, date_echeance = ? WHERE id_jalon = ?",
                j.titre(), j.description(), j.dateEcheance(), idJalon);
    }

    public void supprimer(int idJalon) {
        jdbc.update("DELETE FROM jalon WHERE id_jalon = ?", idJalon);
    }
}
