package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.GenreDAO;
import sk.upjs.ics.model.Genre;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.List;

public class PostgresGenreDAO implements GenreDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public List<Genre> findAll() {
        return jdbcTemplate.query("SELECT * FROM genres ORDER BY name, id", this::mapGenre);
    }

    @Override
    public Genre findById(long id) {
        return findOne("SELECT * FROM genres WHERE id = ?", id);
    }

    @Override
    public Genre findByName(String name) {
        return findOne("SELECT * FROM genres WHERE LOWER(name) = LOWER(?)", name);
    }

    private Genre findOne(String sql, Object... args) {
        List<Genre> rows = jdbcTemplate.query(sql, this::mapGenre, args);
        if (rows.size() > 1) {
            throw new IllegalStateException("Multiple genre rows match the query.");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Genre mapGenre(ResultSet rs, int rowNum) throws SQLException {
        Genre value = new Genre();
        value.setId(rs.getLong("id"));
        value.setName(rs.getString("name"));
        return value;
    }

}
