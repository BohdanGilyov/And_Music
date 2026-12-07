package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

class PostgresSongDAOTest extends DaoTestBase {
    private final SongDAO dao = Factory.INSTANCE.getSongDAO();
    @Test
    void testCreateNullableFields() {
        Song song = newSong(newArtist());
        Song found = dao.findById(song.getId());
        assertEquals(song.getTitle(), found.getTitle());
        assertEquals(song.getArtistId(), found.getArtistId());
        assertNull(found.getAlbumId());
        assertNull(found.getGenreId());
        assertNull(found.getMoodId());
        assertNull(found.getDurationSeconds());
        assertNull(found.getJamendoId());
        assertNull(found.getUploadedByUserId());
        assertTrue(found.isPublic());
        assertNotNull(found.getCreatedAt());
        assertNotNull(found.getUpdatedAt());
    }

    @Test
    void testSearchAndFilters() {
        Artist artist = newArtist();
        Album album = newAlbum(artist);
        Song song = newSong(artist);
        song.setAlbumId(album.getId());
        song.setGenreId(Factory.INSTANCE.getGenreDAO().findByName("Rock").getId());
        song.setMoodId(Factory.INSTANCE.getMoodDAO().findByName("Happy").getId());
        dao.update(song);
        assertTrue(dao.search(song.getTitle().toUpperCase(Locale.ROOT)).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(dao.search(artist.getName()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(dao.search(album.getTitle()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(dao.findByArtist(artist.getName()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(dao.findByAlbum(album.getTitle()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(dao.findByGenre("rock").stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(dao.findByMood("happy").stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(dao.findAllPublic().stream().anyMatch(s -> s.getId().equals(song.getId())));
        song.setPublic(false);
        dao.update(song);
        assertFalse(dao.findAllPublic().stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertFalse(dao.search(song.getTitle()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertFalse(dao.findByArtist(artist.getName()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertFalse(dao.findByAlbum(album.getTitle()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertFalse(dao.findByGenre("rock").stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertFalse(dao.findByMood("happy").stream().anyMatch(s -> s.getId().equals(song.getId())));
    }

    @Test
    void testUpdateAndJamendoId() {
        Song song = newSong(newArtist());
        song.setJamendoId(externalId());
        song.setTitle(uniqueName());
        song.setDurationSeconds(180);
        song.setCoverUrl("https://example.com/cover.jpg");
        song.setLocalAudioPath("music/song.mp3");
        song.setAudioUrl("https://example.com/song.mp3");
        song.setLicenseUrl("https://example.com/license");
        song.setJamendoPageUrl("https://example.com/track");
        song.setUploadedByUserId(newUser().getId());
        Song updated = dao.update(song);
        Song found = dao.findByJamendoId(song.getJamendoId());
        assertEquals(updated.getId(), found.getId());
        assertEquals(song.getTitle(), found.getTitle());
        assertEquals(song.getDurationSeconds(), found.getDurationSeconds());
        assertEquals(song.getCoverUrl(), found.getCoverUrl());
        assertEquals(song.getLocalAudioPath(), found.getLocalAudioPath());
        assertEquals(song.getAudioUrl(), found.getAudioUrl());
        assertEquals(song.getLicenseUrl(), found.getLicenseUrl());
        assertEquals(song.getJamendoPageUrl(), found.getJamendoPageUrl());
        assertEquals(song.getUploadedByUserId(), found.getUploadedByUserId());
    }

    @Test
    void testDelete() {
        Song song = newSong(newArtist());
        dao.delete(song.getId());
        assertNull(dao.findById(song.getId()));
        assertNull(dao.findById(-1L));
    }

    @Test
    void testInvalidDuration() {
        Song song = newSong(newArtist());
        song.setDurationSeconds(0);
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> dao.update(song));
    }
}
