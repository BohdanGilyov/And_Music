package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import java.time.LocalDate;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

class PostgresAlbumDAOTest extends DaoTestBase {
    private final AlbumDAO dao = Factory.INSTANCE.getAlbumDAO();
    @Test
    void testCreateAndSearch() {
        Artist artist = newArtist();
        Album album = newAlbum(artist);
        assertNotNull(album.getId());
        Album found = dao.findById(album.getId());
        assertEquals(album.getTitle(), found.getTitle());
        assertEquals(artist.getId().longValue(), found.getArtistId());
        assertNull(found.getReleaseDate());
        assertTrue(dao.findAll().stream().anyMatch(a -> a.getId().equals(album.getId())));
        assertEquals(album.getId(), dao.findByArtistId(artist.getId()).get(0).getId());
        assertEquals(album.getId(), dao.findByTitle(album.getTitle().toUpperCase(Locale.ROOT)).get(0).getId());
    }

    @Test
    void testUpdate() {
        Album album = newAlbum(newArtist());
        album.setJamendoId(externalId());
        album.setTitle(uniqueName());
        album.setReleaseDate(LocalDate.of(2025, 1, 1));
        album.setCoverUrl("https://example.com/album.jpg");
        dao.update(album);
        Album found = dao.findByJamendoId(album.getJamendoId());
        assertEquals(album.getId(), found.getId());
        assertEquals(album.getTitle(), found.getTitle());
        assertEquals(album.getReleaseDate(), found.getReleaseDate());
        assertEquals(album.getCoverUrl(), found.getCoverUrl());
    }

    @Test
    void testDelete() {
        Album album = newAlbum(newArtist());
        dao.delete(album.getId());
        assertNull(dao.findById(album.getId()));
        assertNull(dao.findById(-1));
    }
}
