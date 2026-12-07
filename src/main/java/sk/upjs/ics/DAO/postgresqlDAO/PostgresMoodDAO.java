package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.MoodDAO;
import sk.upjs.ics.model.Mood;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.List;

public class PostgresMoodDAO implements MoodDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public List<Mood> findAll() {
        return jdbcTemplate.query("SELECT * FROM moods ORDER BY name, id", this::mapMood);
    }

    @Override
    public Mood findById(long id) {
        return findOne("SELECT * FROM moods WHERE id = ?", id);
    }

    @Override
    public Mood findByName(String name) {
        return findOne("SELECT * FROM moods WHERE LOWER(name) = LOWER(?)", name);
    }

    private Mood findOne(String sql, Object... args) {
        List<Mood> rows = jdbcTemplate.query(sql, this::mapMood, args);
        if (rows.size() > 1) {
            throw new IllegalStateException("Multiple mood rows match the query.");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Mood mapMood(ResultSet rs, int rowNum) throws SQLException {
        Mood value = new Mood();
        value.setId(rs.getLong("id"));
        value.setName(rs.getString("name"));
        return value;
    }

}
