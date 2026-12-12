package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.AlbumDAO;
import sk.upjs.ics.model.Album;
import sk.upjs.ics.model.AlbumMatch;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class PostgresAlbumDAO implements AlbumDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public Album findById(long id) {
        return findOne("SELECT * FROM albums WHERE id = ?", id);
    }

    @Override
    public Album findByJamendoId(long jamendoId) {
        return findOne("SELECT * FROM albums WHERE jamendo_id = ?", jamendoId);
    }

    @Override
    public List<Album> findAll() {
        return jdbcTemplate.query("SELECT * FROM albums ORDER BY title, id", this::mapAlbum);
    }

    @Override
    public List<Album> findByTitle(String title) {
        return jdbcTemplate.query("SELECT * FROM albums WHERE STRPOS(LOWER(title), LOWER(?)) > 0 ORDER BY title, id",
                this::mapAlbum, title);
    }

    @Override
    public List<AlbumMatch> searchCatalog(String title) {
        return jdbcTemplate.query("""
                SELECT al.id, al.jamendo_id, al.title, a.name AS artist_name
                FROM albums al JOIN artists a ON a.id = al.artist_id
                WHERE STRPOS(LOWER(al.title), LOWER(?)) > 0
                ORDER BY al.title, al.id
                """, (rs, row) -> new AlbumMatch(rs.getLong("id"),
                        rs.getObject("jamendo_id", Long.class), rs.getString("title"),
                        rs.getString("artist_name")), title);
    }

    @Override
    public void create(Album album) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO albums (jamendo_id, artist_id, title, release_date, cover_url)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, Long.class, album.getJamendoId(), album.getArtistId(), album.getTitle(), album.getReleaseDate(), album.getCoverUrl());
        album.setId(id);
    }

    @Override
    public void update(Album album) {
        int rows = jdbcTemplate.update("""
                UPDATE albums SET jamendo_id = ?, artist_id = ?, title = ?, release_date = ?, cover_url = ?
                WHERE id = ?
                """, album.getJamendoId(), album.getArtistId(), album.getTitle(), album.getReleaseDate(), album.getCoverUrl(), album.getId());
        if (rows == 0) {
            throw new IllegalArgumentException("Album not found.");
        }
    }

    @Override
    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM albums WHERE id = ?", id);
    }

    @Override
    public List<Album> findByArtistId(long artistId) {
        return jdbcTemplate.query("SELECT * FROM albums WHERE artist_id = ? ORDER BY title, id", this::mapAlbum, artistId);
    }

    private Album findOne(String sql, Object... args) {
        List<Album> rows = jdbcTemplate.query(sql, this::mapAlbum, args);
        if (rows.size() > 1) {
            throw new IllegalStateException("Multiple album rows match the query.");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Album mapAlbum(ResultSet rs, int rowNum) throws SQLException {
        Album value = new Album();
        value.setId(rs.getLong("id"));
        value.setJamendoId(rs.getObject("jamendo_id", Long.class));
        value.setArtistId(rs.getLong("artist_id"));
        value.setTitle(rs.getString("title"));
        value.setReleaseDate(rs.getObject("release_date", LocalDate.class));
        value.setCoverUrl(rs.getString("cover_url"));
        return value;
    }

}
