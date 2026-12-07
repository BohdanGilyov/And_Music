package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.Artist;
import sk.upjs.ics.model.User;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.*;

class PostgresArtistDAOTest {
    private final PostgresArtistDAO artistDAO = new PostgresArtistDAO();
    private final PostgresUserDAO userDAO = new PostgresUserDAO();
    private Artist artist;

    @BeforeEach
    void setUp() {
        artist = new Artist();
        artist.setName("Test Artist " + UUID.randomUUID());
        artist.setDescription("Test description");
        artistDAO.create(artist);
    }

    @AfterEach
    void tearDown() {
        if (artist != null && artist.getId() != null) {
            artistDAO.delete(artist.getId());
        }
    }

    @Test
    void testCreate() {
        assertNotNull(artist.getId());
        Artist found = artistDAO.findById(artist.getId());
        assertNotNull(found);
        assertEquals(artist.getName(), found.getName());
        assertEquals(artist.getDescription(), found.getDescription());
        assertNull(found.getJamendoId());
    }

    @Test
    void testFindById() {
        Artist found = artistDAO.findById(artist.getId());
        assertNotNull(found);
        assertEquals(artist.getId(), found.getId());
        assertEquals(artist.getName(), found.getName());
    }

    @Test
    void testFindByJamendoId() {
        long jamendoId = ThreadLocalRandom.current().nextLong(1_000_000_000_000L, Long.MAX_VALUE);
        artist.setJamendoId(jamendoId);
        artistDAO.update(artist);
        Artist found = artistDAO.findByJamendoId(jamendoId);
        assertNotNull(found);
        assertEquals(artist.getId(), found.getId());
        assertEquals(artist.getJamendoId(), found.getJamendoId());
    }

    @Test
    void testFindByName() {
        String searchName = artist.getName().toUpperCase(Locale.ROOT);
        List<Artist> artists = artistDAO.findByName(searchName);
        assertTrue(artists.stream().anyMatch(a -> a.getId().equals(artist.getId())));
    }

    @Test
    void testFindAll() {
        List<Artist> artists = artistDAO.findAll();
        assertTrue(artists.stream().anyMatch(a -> a.getId().equals(artist.getId())));
    }

    @Test
    void testUpdate() {
        String newName = "Updated Artist " + UUID.randomUUID();
        artist.setName(newName);
        artist.setDescription("Updated description");
        artistDAO.update(artist);
        Artist updated = artistDAO.findById(artist.getId());
        assertNotNull(updated);
        assertEquals(newName, updated.getName());
        assertEquals("Updated description", updated.getDescription());
    }

    @Test
    void testDelete() {
        long id = artist.getId();
        artistDAO.delete(id);
        assertNull(artistDAO.findById(id));
        artist = null;
    }

    @Test
    void testArtistNotFound() {
        assertNull(artistDAO.findById(-1L));
    }

    @Test
    void testUserArtistRelation() {
        String username = "test_" + UUID.randomUUID();
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPasswordHash("test_hash");
        user.setRole(User.Role.ARTIST);
        User savedUser = userDAO.create(user);
        assertNotNull(savedUser);
        try {
            assertTrue(artistDAO.findByUserId(savedUser.getId()).isEmpty());
            artistDAO.addArtistToUser(savedUser.getId(), artist.getId());
            List<Artist> artists = artistDAO.findByUserId(savedUser.getId());
            assertEquals(1, artists.size());
            assertEquals(artist.getId(), artists.getFirst().getId());
            artistDAO.addArtistToUser(savedUser.getId(), artist.getId());
            assertEquals(1, artistDAO.findByUserId(savedUser.getId()).size());
            artistDAO.removeArtistFromUser(savedUser.getId(), artist.getId());
            assertTrue(artistDAO.findByUserId(savedUser.getId()).isEmpty());
        } finally {
            userDAO.delete(savedUser.getId());
        }
    }
}
