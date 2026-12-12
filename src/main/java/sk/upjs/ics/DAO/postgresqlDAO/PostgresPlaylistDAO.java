package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.PlaylistDAO;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.Song;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

public class PostgresPlaylistDAO implements PlaylistDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public Playlist findById(long id) {
        return findOne("SELECT * FROM playlists WHERE id = ?", id);
    }

    @Override
    public List<Playlist> findByUserId(long userId) {
        return jdbcTemplate.query("SELECT * FROM playlists WHERE user_id = ? ORDER BY name, id", this::mapPlaylist, userId);
    }

    @Override
    public List<Playlist> findPublicPlaylists() {
        return jdbcTemplate.query("SELECT * FROM playlists WHERE is_public = TRUE ORDER BY name, id", this::mapPlaylist);
    }

    @Override
    public List<Playlist> findByName(String name) {
        return jdbcTemplate.query("""
                SELECT * FROM playlists WHERE is_public = TRUE
                AND STRPOS(LOWER(name), LOWER(?)) > 0 ORDER BY name, id
                """, this::mapPlaylist, name);
    }

    @Override
    public void create(Playlist playlist) {
        Playlist saved = findOne("""
                INSERT INTO playlists (user_id, name, is_public) VALUES (?, ?, ?) RETURNING *
                """, playlist.getUserId(), playlist.getName(), playlist.isPublic());
        playlist.setId(saved.getId());
        playlist.setCreatedAt(saved.getCreatedAt());
    }

    @Override
    public void update(Playlist playlist) {
        int rows = jdbcTemplate.update("""
                UPDATE playlists SET name = ?, is_public = ? WHERE id = ? AND user_id = ?
                """, playlist.getName(), playlist.isPublic(), playlist.getId(), playlist.getUserId());
        if (rows == 0) {
            throw new IllegalArgumentException("Playlist not found for this user.");
        }
    }

    @Override
    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM playlists WHERE id = ?", id);
    }

    @Override
    public List<Song> findSongs(long playlistId) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s JOIN playlist_songs ps ON s.id = ps.song_id
                WHERE ps.playlist_id = ? ORDER BY ps.position
                """, PostgresSongDAO::mapSong, playlistId);
    }

    @Override
    public List<Song> findVisibleSongs(long playlistId, long viewerId) {
        // A public playlist never grants access to the owner's private tracks.
        return jdbcTemplate.query("""
                SELECT s.* FROM playlist_songs ps
                JOIN playlists p ON p.id = ps.playlist_id
                JOIN songs s ON s.id = ps.song_id
                WHERE p.id = ? AND (p.is_public OR p.user_id = ?)
                  AND (s.is_public OR (p.user_id = ? AND EXISTS (
                      SELECT 1 FROM user_artists ua JOIN users u ON u.id = ua.user_id
                      WHERE ua.artist_id = s.artist_id AND u.id = ? AND u.active AND u.role <> 'LISTENER'
                  )))
                ORDER BY ps.position
                """, PostgresSongDAO::mapSong, playlistId, viewerId, viewerId, viewerId);
    }

    @Override
    public boolean addSong(long playlistId, long songId) {
        // Lock the playlist so concurrent adds cannot choose the same position.
        TransactionTemplate transaction = new TransactionTemplate(
                new DataSourceTransactionManager(DatabaseConnection.getDataSource()));
        return transaction.execute(status -> {
            List<Long> ids = jdbcTemplate.queryForList(
                    "SELECT id FROM playlists WHERE id = ? FOR UPDATE", Long.class, playlistId);
            if (ids.isEmpty()) {
                throw new IllegalArgumentException("Playlist not found.");
            }
            return jdbcTemplate.update("""
                    INSERT INTO playlist_songs (playlist_id, song_id, position)
                    SELECT ?, ?, COALESCE(MAX(position), 0) + 1
                    FROM playlist_songs WHERE playlist_id = ?
                    ON CONFLICT (playlist_id, song_id) DO NOTHING
                    """, playlistId, songId, playlistId) == 1;
        });
    }

    @Override
    public void removeSong(long playlistId, long songId) {
        jdbcTemplate.update("DELETE FROM playlist_songs WHERE playlist_id = ? AND song_id = ?", playlistId, songId);
    }

    private Playlist findOne(String sql, Object... args) {
        List<Playlist> rows = jdbcTemplate.query(sql, this::mapPlaylist, args);
        if (rows.size() > 1) {
            throw new IllegalStateException("Multiple playlist rows match the query.");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Playlist mapPlaylist(ResultSet rs, int rowNum) throws SQLException {
        Playlist value = new Playlist();
        value.setId(rs.getLong("id"));
        value.setUserId(rs.getLong("user_id"));
        value.setName(rs.getString("name"));
        value.setPublic(rs.getBoolean("is_public"));
        value.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return value;
    }

}
