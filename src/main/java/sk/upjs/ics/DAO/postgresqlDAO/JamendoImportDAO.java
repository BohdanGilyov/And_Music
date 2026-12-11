package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.api.MusicTags;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JamendoImportDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();
    private final TransactionTemplate transaction = new TransactionTemplate(
            new DataSourceTransactionManager(DatabaseConnection.getDataSource()));

    // The checked SQLException is retained for existing MusicService callers.
    public long save(JamendoTrack track) throws SQLException {
        try {
            return transaction.execute(status -> {
                long artistId = saveArtist(track);
                Long albumId = track.albumId() == null ? null : saveAlbum(track, artistId);
                return saveSong(track, artistId, albumId);
            });
        } catch (DataAccessException e) {
            throw new SQLException("Could not import Jamendo track.", e);
        }
    }

    private long saveArtist(JamendoTrack track) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO artists (jamendo_id, name) VALUES (?, ?)
                ON CONFLICT (jamendo_id) DO UPDATE SET name = EXCLUDED.name
                RETURNING id
                """, Long.class, track.artistId(), track.artistName());
    }

    private long saveAlbum(JamendoTrack track, long artistId) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO albums (jamendo_id, artist_id, title, cover_url) VALUES (?, ?, ?, ?)
                ON CONFLICT (jamendo_id) DO UPDATE SET title = EXCLUDED.title,
                    cover_url = EXCLUDED.cover_url
                RETURNING id
                """, Long.class, track.albumId(), artistId, track.albumName(), track.albumImage());
    }

    private Long matchTag(List<String> tags, boolean genre) {
        if (tags.isEmpty()) return null;
        Map<String, Long> catalog = new HashMap<>();
        jdbcTemplate.query(genre ? "SELECT id, name FROM genres ORDER BY id" : "SELECT id, name FROM moods ORDER BY id",
                rs -> { catalog.putIfAbsent(MusicTags.normalize(rs.getString("name")), rs.getLong("id")); });
        return MusicTags.firstKnown(tags, catalog);
    }

    private long saveSong(JamendoTrack track, long artistId, Long albumId) {
        Long genreId = matchTag(track.genres(), true);
        Long moodId = matchTag(track.moodTags(), false);
        return jdbcTemplate.queryForObject("""
                INSERT INTO songs (jamendo_id, artist_id, album_id, title, duration_seconds,
                    cover_url, audio_url, license_url, jamendo_page_url, genre_id, mood_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (jamendo_id) DO UPDATE SET title = EXCLUDED.title,
                    artist_id = EXCLUDED.artist_id, album_id = EXCLUDED.album_id,
                    duration_seconds = EXCLUDED.duration_seconds, cover_url = EXCLUDED.cover_url,
                    audio_url = EXCLUDED.audio_url, license_url = EXCLUDED.license_url,
                    jamendo_page_url = EXCLUDED.jamendo_page_url,
                    genre_id = COALESCE(songs.genre_id, EXCLUDED.genre_id),
                    mood_id = COALESCE(songs.mood_id, EXCLUDED.mood_id)
                RETURNING id
                """, Long.class, track.id(), artistId, albumId, track.name(),
                track.duration() > 0 ? track.duration() : null, track.image(),
                track.audio(), track.licenseUrl(), track.shareUrl(), genreId, moodId);
    }
}
