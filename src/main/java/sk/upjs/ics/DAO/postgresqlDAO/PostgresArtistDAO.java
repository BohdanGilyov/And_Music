package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.ArtistDAO;
import sk.upjs.ics.model.Artist;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.List;

public class PostgresArtistDAO implements ArtistDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public Artist findById(long id) {
        return findOne("SELECT * FROM artists WHERE id = ?", id);
    }

    @Override
    public Artist findByJamendoId(long jamendoId) {
        return findOne("SELECT * FROM artists WHERE jamendo_id = ?", jamendoId);
    }

    @Override
    public List<Artist> findAll() {
        return jdbcTemplate.query("SELECT * FROM artists ORDER BY name, id", this::mapArtist);
    }

    @Override
    public List<Artist> findByName(String name) {
        return jdbcTemplate.query("SELECT * FROM artists WHERE STRPOS(LOWER(name), LOWER(?)) > 0 ORDER BY name, id",
                this::mapArtist, name);
    }

    @Override
    public void create(Artist artist) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO artists (jamendo_id, name, description)
                VALUES (?, ?, ?) RETURNING id
                """, Long.class, artist.getJamendoId(), artist.getName(), artist.getDescription());
        artist.setId(id);
    }

    @Override
    public void update(Artist artist) {
        int rows = jdbcTemplate.update("""
                UPDATE artists SET jamendo_id = ?, name = ?, description = ?
                WHERE id = ?
                """, artist.getJamendoId(), artist.getName(), artist.getDescription(), artist.getId());
        if (rows == 0) {
            throw new IllegalArgumentException("Artist not found.");
        }
    }

    @Override
    public boolean lockManagedArtist(long userId, long artistId) {
        return !jdbcTemplate.queryForList("""
                SELECT a.id FROM artists a
                JOIN user_artists ua ON ua.artist_id = a.id
                JOIN users u ON u.id = ua.user_id
                WHERE a.id = ? AND u.id = ? AND u.active AND u.role <> 'LISTENER'
                FOR UPDATE OF a, ua, u
                """, Long.class, artistId, userId).isEmpty();
    }

    @Override
    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM artists WHERE id = ?", id);
    }

    @Override
    public List<Artist> findByUserId(long userId) {
        return jdbcTemplate.query("""
                SELECT a.* FROM artists a JOIN user_artists ua ON a.id = ua.artist_id
                WHERE ua.user_id = ? ORDER BY a.name, a.id
                """, this::mapArtist, userId);
    }

    @Override
    public void addArtistToUser(long userId, long artistId) {
        jdbcTemplate.update("""
                INSERT INTO user_artists (user_id, artist_id) VALUES (?, ?)
                ON CONFLICT (user_id, artist_id) DO NOTHING
                """, userId, artistId);
    }

    @Override
    public void removeArtistFromUser(long userId, long artistId) {
        jdbcTemplate.update("DELETE FROM user_artists WHERE user_id = ? AND artist_id = ?", userId, artistId);
    }

    private Artist findOne(String sql, Object... args) {
        List<Artist> rows = jdbcTemplate.query(sql, this::mapArtist, args);
        if (rows.size() > 1) {
            throw new IllegalStateException("Multiple artist rows match the query.");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Artist mapArtist(ResultSet rs, int rowNum) throws SQLException {
        Artist value = new Artist();
        value.setId(rs.getLong("id"));
        value.setJamendoId(rs.getObject("jamendo_id", Long.class));
        value.setName(rs.getString("name"));
        value.setDescription(rs.getString("description"));
        return value;
    }

}
