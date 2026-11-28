package projectflow.repository;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TacheRepository {

    private final JdbcTemplate jdbcTemplate;

    public TacheRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> trouverToutesLesTaches() {

        String sql = "SELECT * FROM tache";

        return jdbcTemplate.queryForList(sql);
    }
}