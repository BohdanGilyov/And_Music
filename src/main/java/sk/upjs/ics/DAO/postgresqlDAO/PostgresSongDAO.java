package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.SongDAO;
import sk.upjs.ics.model.Song;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

public class PostgresSongDAO implements SongDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public Song findById(Long id) {
        return findOne("SELECT * FROM songs WHERE id = ?", id);
    }
    @Override
    public Song findByIdForUpdate(long id) {
        return findOne("SELECT * FROM songs WHERE id = ? FOR UPDATE", id);
    }
    @Override
    public Song findByJamendoId(long jamendoId) {
        return findOne("SELECT * FROM songs WHERE jamendo_id = ?", jamendoId);
    }
    @Override
    public List<Song> findByJamendoIds(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        String parameters = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        return jdbcTemplate.query("SELECT * FROM songs WHERE jamendo_id IN (" + parameters + ")",
                PostgresSongDAO::mapSong, ids.toArray());
    }
    @Override
    public List<Song> findAllPublic() {
        return jdbcTemplate.query("SELECT * FROM songs WHERE is_public = TRUE ORDER BY title, id", PostgresSongDAO::mapSong);
    }
    private static final String DETAILS = """
            SELECT s.*, a.name AS artist_name, al.title AS album_title, al.cover_url AS album_cover
            FROM songs s
            JOIN artists a ON a.id = s.artist_id
            LEFT JOIN albums al ON al.id = s.album_id
            """;

    private Details mapDetails(ResultSet rs, int row) throws SQLException {
        return new Details(mapSong(rs, row), rs.getString("artist_name"),
                rs.getString("album_title"), rs.getString("album_cover"));
    }

    @Override
    public List<Song> search(String query) {
        return searchWithDetails(query, null, null).stream().map(Details::song).toList();
    }

    @Override
    public List<Details> searchWithDetails(String query, Long genreId, Long moodId) {
        return jdbcTemplate.query(DETAILS + """
                WHERE s.is_public
                  AND (CAST(? AS bigint) IS NULL OR s.genre_id = ?)
                  AND (CAST(? AS bigint) IS NULL OR s.mood_id = ?)
                  AND (STRPOS(LOWER(s.title), LOWER(?)) > 0
                    OR STRPOS(LOWER(a.name), LOWER(?)) > 0
                    OR STRPOS(LOWER(al.title), LOWER(?)) > 0)
                ORDER BY s.title, s.id
                """, this::mapDetails, genreId, genreId, moodId, moodId, query, query, query);
    }

    @Override
    public List<Details> findDetailsByJamendoIds(List<Long> ids) {
        return detailsByIds(ids, "s.jamendo_id");
    }

    @Override
    public List<Details> findDetailsByIds(List<Long> ids) {
        return detailsByIds(ids, "s.id");
    }

    private List<Details> detailsByIds(List<Long> ids, String column) {
        if (ids.isEmpty()) return List.of();
        String parameters = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        return jdbcTemplate.query(DETAILS + "WHERE " + column + " IN (" + parameters + ")",
                this::mapDetails, ids.toArray());
    }

    @Override
    public List<Song> findByArtist(String artistName) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s JOIN artists x ON x.id = s.artist_id
                WHERE s.is_public = TRUE AND STRPOS(LOWER(x.name), LOWER(?)) > 0
                ORDER BY s.title, s.id
                """, PostgresSongDAO::mapSong, artistName);
    }
    @Override
    public List<Song> findPublicByAlbumId(long albumId) {
        return jdbcTemplate.query("SELECT * FROM songs WHERE album_id = ? AND is_public ORDER BY title, id",
                PostgresSongDAO::mapSong, albumId);
    }
    @Override
    public List<Song> findByAlbum(String albumTitle) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s JOIN albums x ON x.id = s.album_id
                WHERE s.is_public = TRUE AND STRPOS(LOWER(x.title), LOWER(?)) > 0
                ORDER BY s.title, s.id
                """, PostgresSongDAO::mapSong, albumTitle);
    }
    @Override
    public List<Song> findByGenre(String genreName) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s JOIN genres x ON x.id = s.genre_id
                WHERE s.is_public = TRUE AND STRPOS(LOWER(x.name), LOWER(?)) > 0
                ORDER BY s.title, s.id
                """, PostgresSongDAO::mapSong, genreName);
    }
    @Override
    public List<Song> findByMood(String moodName) {
        return jdbcTemplate.query("""
                SELECT s.* FROM songs s JOIN moods x ON x.id = s.mood_id
                WHERE s.is_public = TRUE AND STRPOS(LOWER(x.name), LOWER(?)) > 0
                ORDER BY s.title, s.id
                """, PostgresSongDAO::mapSong, moodName);
    }
    @Override
    public List<Song> findLocalByArtistId(long artistId) {
        return jdbcTemplate.query("""
                SELECT * FROM songs WHERE artist_id = ? AND jamendo_id IS NULL
                ORDER BY title, id
                """, PostgresSongDAO::mapSong, artistId);
    }
    @Override
    public Song create(Song song) {
        return findOne("""
                INSERT INTO songs (jamendo_id, artist_id, album_id, genre_id, mood_id, title, duration_seconds,
                    cover_url, local_audio_path, audio_url, license_url, jamendo_page_url, uploaded_by_user_id, is_public)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING *
                """, song.getJamendoId(), song.getArtistId(), song.getAlbumId(), song.getGenreId(), song.getMoodId(), song.getTitle(), song.getDurationSeconds(), song.getCoverUrl(), song.getLocalAudioPath(), song.getAudioUrl(), song.getLicenseUrl(), song.getJamendoPageUrl(), song.getUploadedByUserId(), song.isPublic());
    }
    @Override
    public Song update(Song song) {
        Song updated = findOne("""
                UPDATE songs SET jamendo_id = ?, artist_id = ?, album_id = ?, genre_id = ?, mood_id = ?, title = ?, duration_seconds = ?,
                    cover_url = ?, local_audio_path = ?, audio_url = ?, license_url = ?, jamendo_page_url = ?, uploaded_by_user_id = ?, is_public = ?
                WHERE id = ? RETURNING *
                """, song.getJamendoId(), song.getArtistId(), song.getAlbumId(), song.getGenreId(), song.getMoodId(), song.getTitle(), song.getDurationSeconds(), song.getCoverUrl(), song.getLocalAudioPath(), song.getAudioUrl(), song.getLicenseUrl(), song.getJamendoPageUrl(), song.getUploadedByUserId(), song.isPublic(), song.getId());
        if (updated == null) throw new IllegalArgumentException("Song not found.");
        return updated;
    }
    @Override
    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM songs WHERE id = ?", id);
    }
    private Song findOne(String sql, Object... args) {
        List<Song> rows = jdbcTemplate.query(sql, PostgresSongDAO::mapSong, args);
        if (rows.size() > 1) throw new IllegalStateException("Multiple song rows match the query.");
        return rows.isEmpty() ? null : rows.get(0);
    }
    static Song mapSong(ResultSet rs, int rowNum) throws SQLException {
        Song value = new Song();
        value.setId(rs.getLong("id"));
        value.setJamendoId(rs.getObject("jamendo_id", Long.class));
        value.setArtistId(rs.getLong("artist_id"));
        value.setAlbumId(rs.getObject("album_id", Long.class));
        value.setGenreId(rs.getObject("genre_id", Long.class));
        value.setMoodId(rs.getObject("mood_id", Long.class));
        value.setTitle(rs.getString("title"));
        value.setDurationSeconds(rs.getObject("duration_seconds", Integer.class));
        value.setCoverUrl(rs.getString("cover_url"));
        value.setLocalAudioPath(rs.getString("local_audio_path"));
        value.setAudioUrl(rs.getString("audio_url"));
        value.setLicenseUrl(rs.getString("license_url"));
        value.setJamendoPageUrl(rs.getString("jamendo_page_url"));
        value.setUploadedByUserId(rs.getObject("uploaded_by_user_id", Long.class));
        value.setPublic(rs.getBoolean("is_public"));
        value.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        value.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return value;
    }
}
