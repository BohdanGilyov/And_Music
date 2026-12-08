package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

class PostgresArtistDAOTest extends DaoTestBase {
    private final ArtistDAO dao = Factory.INSTANCE.getArtistDAO();
    @Test
    void testCreateAndFind() {
        Artist artist = newArtist();
        assertNotNull(artist.getId());
        Artist found = dao.findById(artist.getId());
        assertEquals(artist.getName(), found.getName());
        assertEquals(artist.getDescription(), found.getDescription());
        assertNull(found.getJamendoId());
        assertTrue(dao.findAll().stream().anyMatch(a -> a.getId().equals(artist.getId())));
        assertTrue(dao.findByName(artist.getName().toUpperCase(Locale.ROOT)).stream().anyMatch(a -> a.getId().equals(artist.getId())));
    }

    @Test
    void testUpdateAndFindByJamendoId() {
        Artist artist = newArtist();
        artist.setJamendoId(externalId());
        artist.setName(uniqueName());
        artist.setDescription("Updated");
        dao.update(artist);
        Artist found = dao.findByJamendoId(artist.getJamendoId());
        assertEquals(artist.getId(), found.getId());
        assertEquals(artist.getName(), found.getName());
        assertEquals("Updated", found.getDescription());
    }

    @Test
    void testDelete() {
        Artist artist = newArtist();
        dao.delete(artist.getId());
        assertNull(dao.findById(artist.getId()));
        assertNull(dao.findById(-1));
    }

    @Test
    void testUserArtistRelation() {
        User first = newUser();
        User second = newUser();
        Artist artist = newArtist();
        assertTrue(dao.findByUserId(first.getId()).isEmpty());
        dao.addArtistToUser(first.getId(), artist.getId());
        dao.addArtistToUser(first.getId(), artist.getId());
        dao.addArtistToUser(second.getId(), artist.getId());
        assertEquals(1, dao.findByUserId(first.getId()).size());
        assertEquals(artist.getId(), dao.findByUserId(second.getId()).get(0).getId());
        dao.removeArtistFromUser(first.getId(), artist.getId());
        assertTrue(dao.findByUserId(first.getId()).isEmpty());
        assertEquals(1, dao.findByUserId(second.getId()).size());
    }
}
