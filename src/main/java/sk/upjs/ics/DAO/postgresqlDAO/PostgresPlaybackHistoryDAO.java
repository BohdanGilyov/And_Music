package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.PlaybackHistoryDAO;
import sk.upjs.ics.model.PlaybackHistory;
import sk.upjs.ics.model.Song;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

public class PostgresPlaybackHistoryDAO implements PlaybackHistoryDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public PlaybackHistory add(long userId, long songId) {
        return findOne("INSERT INTO playback_history (user_id, song_id) VALUES (?, ?) RETURNING *", userId, songId);
    }

    @Override
    public PlaybackHistory findById(long id) {
        return findOne("SELECT * FROM playback_history WHERE id = ?", id);
    }

    @Override
    public List<PlaybackHistory> findByUserId(long userId) {
        return jdbcTemplate.query("SELECT * FROM playback_history WHERE user_id = ? ORDER BY played_at DESC, id DESC", this::mapPlaybackHistory, userId);
    }

    @Override
    public List<Song> recentSongs(long userId, int limit) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s
                JOIN (SELECT DISTINCT ON (song_id) song_id, played_at, id
                      FROM playback_history WHERE user_id = ?
                      ORDER BY song_id, played_at DESC, id DESC) h ON h.song_id = s.id
                WHERE s.is_public OR EXISTS (
                    SELECT 1 FROM user_artists ua JOIN users u ON u.id = ua.user_id
                    WHERE ua.artist_id = s.artist_id AND u.id = ? AND u.role <> 'LISTENER')
                ORDER BY h.played_at DESC, h.id DESC LIMIT ?
                """, PostgresSongDAO::mapSong, userId, userId, limit);
    }

    @Override
    public void updateProgress(long id, int progressSeconds, boolean completed) {
        int rows = jdbcTemplate.update("UPDATE playback_history SET progress_seconds = ?, completed = ? WHERE id = ?", progressSeconds, completed, id);
        if (rows == 0) {
            throw new IllegalArgumentException("Playback history entry not found.");
        }
    }

    @Override
    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM playback_history WHERE id = ?", id);
    }

    @Override
    public void clear(long userId) {
        jdbcTemplate.update("DELETE FROM playback_history WHERE user_id = ?", userId);
    }

    private PlaybackHistory findOne(String sql, Object... args) {
        List<PlaybackHistory> rows = jdbcTemplate.query(sql, this::mapPlaybackHistory, args);
        if (rows.size() > 1) {
            throw new IllegalStateException("Multiple playbackhistory rows match the query.");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private PlaybackHistory mapPlaybackHistory(ResultSet rs, int rowNum) throws SQLException {
        PlaybackHistory value = new PlaybackHistory();
        value.setId(rs.getLong("id"));
        value.setUserId(rs.getLong("user_id"));
        value.setSongId(rs.getLong("song_id"));
        value.setPlayedAt(rs.getObject("played_at", OffsetDateTime.class));
        value.setProgressSeconds(rs.getInt("progress_seconds"));
        value.setCompleted(rs.getBoolean("completed"));
        return value;
    }

}
