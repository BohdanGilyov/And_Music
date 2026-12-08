package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;

class PostgresFavoriteSongDAOTest extends DaoTestBase {
    private final FavoriteSongDAO dao = Factory.INSTANCE.getFavoriteSongDAO();
    @Test
    void testAddFindAndRemove() {
        User user = newUser();
        User other = newUser();
        Song song = newSong(newArtist());
        assertFalse(dao.isFavorite(user.getId(), song.getId()));
        dao.add(user.getId(), song.getId());
        dao.add(user.getId(), song.getId());
        assertTrue(dao.isFavorite(user.getId(), song.getId()));
        assertFalse(dao.isFavorite(other.getId(), song.getId()));
        assertEquals(1, dao.findByUserId(user.getId()).size());
        assertEquals(song.getId(), dao.findByUserId(user.getId()).get(0).getId());
        assertTrue(dao.findByUserId(other.getId()).isEmpty());
        dao.remove(user.getId(), song.getId());
        assertFalse(dao.isFavorite(user.getId(), song.getId()));
        assertTrue(dao.findByUserId(user.getId()).isEmpty());
    }

    @Test
    void testCascadeWhenSongDeleted() {
        User user = newUser();
        Song song = newSong(newArtist());
        dao.add(user.getId(), song.getId());
        Factory.INSTANCE.getSongDAO().delete(song.getId());
        assertTrue(dao.findByUserId(user.getId()).isEmpty());
    }
}
