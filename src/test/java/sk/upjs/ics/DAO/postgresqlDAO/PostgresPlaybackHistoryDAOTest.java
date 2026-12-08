package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PostgresPlaybackHistoryDAOTest extends DaoTestBase {
    private final PlaybackHistoryDAO dao = Factory.INSTANCE.getPlaybackHistoryDAO();
    @Test
    void testAddAndUpdate() {
        User user = newUser();
        Song song = newSong(newArtist());
        PlaybackHistory entry = dao.add(user.getId(), song.getId());
        assertNotNull(entry.getId());
        assertNotNull(entry.getPlayedAt());
        assertEquals(user.getId().longValue(), entry.getUserId());
        assertEquals(song.getId().longValue(), entry.getSongId());
        assertEquals(0, entry.getProgressSeconds());
        assertFalse(entry.isCompleted());
        dao.updateProgress(entry.getId(), 42, true);
        PlaybackHistory found = dao.findById(entry.getId());
        assertEquals(42, found.getProgressSeconds());
        assertTrue(found.isCompleted());
    }

    @Test
    void testHistoryOrderAndClear() {
        User user = newUser();
        User other = newUser();
        Song song = newSong(newArtist());
        PlaybackHistory first = dao.add(user.getId(), song.getId());
        PlaybackHistory second = dao.add(user.getId(), song.getId());
        PlaybackHistory third = dao.add(other.getId(), song.getId());
        assertEquals(List.of(second.getId(), first.getId()), dao.findByUserId(user.getId()).stream().map(PlaybackHistory::getId).toList());
        dao.delete(first.getId());
        assertNull(dao.findById(first.getId()));
        dao.clear(user.getId());
        assertTrue(dao.findByUserId(user.getId()).isEmpty());
        assertNotNull(dao.findById(third.getId()));
    }

    @Test
    void testInvalidProgress() {
        PlaybackHistory entry = dao.add(newUser().getId(), newSong(newArtist()).getId());
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> dao.updateProgress(entry.getId(), -1, false));
    }
}
