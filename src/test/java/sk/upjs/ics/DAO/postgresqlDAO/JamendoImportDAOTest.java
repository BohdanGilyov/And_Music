package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.*;
import sk.upjs.ics.api.JamendoTrack;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

class JamendoImportDAOTest extends DaoTestBase {
    private final JamendoImportDAO dao = Factory.INSTANCE.getJamendoImportDAO();
    @Test
    void testImportAndDuplicate() throws SQLException {
        long trackId = externalId();
        long artistId = externalId();
        long albumId = externalId();
        JamendoTrack track = new JamendoTrack(trackId, "Track", 123, artistId, "Artist", albumId,
                "Album", "https://example.com/cover", "https://example.com/album", "https://example.com/audio", "https://example.com/license", "https://example.com/share");
        long first = dao.save(track);
        long second = dao.save(track);
        assertEquals(first, second);
        Song saved = Factory.INSTANCE.getSongDAO().findByJamendoId(trackId);
        Artist artist = Factory.INSTANCE.getArtistDAO().findByJamendoId(artistId);
        Album album = Factory.INSTANCE.getAlbumDAO().findByJamendoId(albumId);
        assertEquals(first, saved.getId().longValue());
        assertEquals(artist.getId().longValue(), saved.getArtistId());
        assertEquals(album.getId(), saved.getAlbumId());
        assertEquals("Track", saved.getTitle());
        assertEquals(track.audio(), saved.getAudioUrl());
        assertEquals(track.licenseUrl(), saved.getLicenseUrl());
        assertEquals(track.shareUrl(), saved.getJamendoPageUrl());
        assertEquals(123, saved.getDurationSeconds().intValue());
    }

    @Test
    void importsKnownTagsWithoutOverwritingExistingMetadata() throws SQLException {
        long trackId = externalId(), artistId = externalId();
        JamendoTrack tagged = new JamendoTrack(trackId, "Tagged", 120, artistId, "Artist", null,
                null, null, null, "https://example.com/audio", null, null,
                java.util.List.of("not-in-our-catalog", "hiphop"), java.util.List.of("happy"));
        long id = dao.save(tagged);
        Song saved = Factory.INSTANCE.getSongDAO().findById(id);
        assertEquals(Factory.INSTANCE.getGenreDAO().findByName("Hip Hop").getId(), saved.getGenreId());
        assertEquals(Factory.INSTANCE.getMoodDAO().findByName("Happy").getId(), saved.getMoodId());
        JamendoTrack untagged = new JamendoTrack(trackId, "Tagged", 120, artistId, "Artist", null,
                null, null, null, "https://example.com/audio", null, null);
        assertEquals(id, dao.save(untagged));
        Song again = Factory.INSTANCE.getSongDAO().findById(id);
        assertEquals(saved.getGenreId(), again.getGenreId());
        assertEquals(saved.getMoodId(), again.getMoodId());
    }

    @Test
    void testImportWithoutAlbum() throws SQLException {
        JamendoTrack track = new JamendoTrack(externalId(), "Single", 0, externalId(), "Artist", null,
                null, null, null, null, null, null);
        long id = dao.save(track);
        Song saved = Factory.INSTANCE.getSongDAO().findById(id);
        assertNull(saved.getAlbumId());
        assertNull(saved.getDurationSeconds());
    }

    @Test
    void testImportRollback() throws SQLException {
        // End the outer test transaction to test the import's own transaction.
        rollbackTestTransaction();
        long trackId = externalId();
        long artistId = externalId();
        long albumId = externalId();
        assertNull(Factory.INSTANCE.getSongDAO().findByJamendoId(trackId));
        assertNull(Factory.INSTANCE.getArtistDAO().findByJamendoId(artistId));
        assertNull(Factory.INSTANCE.getAlbumDAO().findByJamendoId(albumId));
        JamendoTrack invalid = new JamendoTrack(trackId, null, 123, artistId, uniqueName(), albumId,
                uniqueName(), null, null, null, null, null);
        try {
            assertThrows(SQLException.class, () -> dao.save(invalid));
            assertNull(Factory.INSTANCE.getSongDAO().findByJamendoId(trackId));
            assertNull(Factory.INSTANCE.getArtistDAO().findByJamendoId(artistId));
            assertNull(Factory.INSTANCE.getAlbumDAO().findByJamendoId(albumId));
        } finally {
            // Clean up only the test's own IDs if the import ever fails to roll back.
            jdbcTemplate.update("DELETE FROM songs WHERE jamendo_id = ?", trackId);
            jdbcTemplate.update("DELETE FROM albums WHERE jamendo_id = ?", albumId);
            jdbcTemplate.update("DELETE FROM artists WHERE jamendo_id = ?", artistId);
        }
    }
}
