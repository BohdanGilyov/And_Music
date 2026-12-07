package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import java.util.List;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

class PostgresPlaylistDAOTest extends DaoTestBase {
    private final PlaylistDAO dao = Factory.INSTANCE.getPlaylistDAO();
    @Test
    void testCreateFindAndUpdate() {
        User user = newUser();
        Playlist playlist = newPlaylist(user);
        assertNotNull(playlist.getId());
        assertNotNull(playlist.getCreatedAt());
        assertEquals(playlist.getName(), dao.findById(playlist.getId()).getName());
        assertEquals(1, dao.findByUserId(user.getId()).size());
        assertTrue(dao.findByUserId(newUser().getId()).isEmpty());
        assertFalse(dao.findById(playlist.getId()).isPublic());
        assertTrue(dao.findByName(playlist.getName()).isEmpty());
        playlist.setName(uniqueName());
        playlist.setPublic(true);
        dao.update(playlist);
        assertTrue(dao.findById(playlist.getId()).isPublic());
        assertEquals(playlist.getName(), dao.findById(playlist.getId()).getName());
        assertTrue(dao.findPublicPlaylists().stream().anyMatch(p -> p.getId().equals(playlist.getId())));
        assertTrue(dao.findByName(playlist.getName().toUpperCase(Locale.ROOT)).stream().anyMatch(p -> p.getId().equals(playlist.getId())));
    }

    @Test
    void testSongOrderAndDuplicates() {
        Playlist playlist = newPlaylist(newUser());
        Artist artist = newArtist();
        Song first = newSong(artist);
        Song second = newSong(artist);
        Song third = newSong(artist);
        dao.addSong(playlist.getId(), first.getId());
        dao.addSong(playlist.getId(), second.getId());
        dao.addSong(playlist.getId(), first.getId());
        assertEquals(List.of(first.getId(), second.getId()), dao.findSongs(playlist.getId()).stream().map(Song::getId).toList());
        dao.removeSong(playlist.getId(), first.getId());
        dao.addSong(playlist.getId(), third.getId());
        assertEquals(List.of(second.getId(), third.getId()), dao.findSongs(playlist.getId()).stream().map(Song::getId).toList());
    }

    @Test
    void testDeleteAndCascade() {
        Playlist playlist = newPlaylist(newUser());
        Song song = newSong(newArtist());
        dao.addSong(playlist.getId(), song.getId());
        dao.delete(playlist.getId());
        assertNull(dao.findById(playlist.getId()));
        assertTrue(dao.findSongs(playlist.getId()).isEmpty());
        assertNotNull(Factory.INSTANCE.getSongDAO().findById(song.getId()));
    }
}
