package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.FavoriteSongDAO;
import sk.upjs.ics.model.Song;

import java.util.List;

public class PostgresFavoriteSongDAO implements FavoriteSongDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public List<Song> findByUserId(long userId) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s JOIN favorite_songs f ON f.song_id = s.id
                WHERE f.user_id = ? ORDER BY f.added_at DESC, f.song_id DESC
                """, PostgresSongDAO::mapSong, userId);
    }

    @Override
    public List<Song> findVisibleByUserId(long userId) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s JOIN favorite_songs f ON f.song_id = s.id
                WHERE f.user_id = ? AND (s.is_public OR EXISTS (
                    SELECT 1 FROM user_artists ua JOIN users u ON u.id = ua.user_id
                    WHERE ua.artist_id = s.artist_id AND u.id = f.user_id AND u.active AND u.role <> 'LISTENER'
                ))
                ORDER BY f.added_at DESC, f.song_id DESC
                """, PostgresSongDAO::mapSong, userId);
    }

    @Override
    public boolean isFavorite(long userId, long songId) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM favorite_songs WHERE user_id = ? AND song_id = ?)
                """, Boolean.class, userId, songId));
    }

    @Override
    public void add(long userId, long songId) {
        jdbcTemplate.update("""
                INSERT INTO favorite_songs (user_id, song_id) VALUES (?, ?)
                ON CONFLICT (user_id, song_id) DO NOTHING
                """, userId, songId);
    }

    @Override
    public void remove(long userId, long songId) {
        jdbcTemplate.update("DELETE FROM favorite_songs WHERE user_id = ? AND song_id = ?", userId, songId);
    }

}
