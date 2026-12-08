package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
class PlaybackHistoryServiceTest extends ServiceTestBase {
    @Test
    void testProgressAndOwnership() {
        User owner = newMusician();
        User listener = newUser();
        User other = newUser();
        Song song = newSong(owner, newArtist(owner), true);
        PlaybackHistoryService service = factory.getPlaybackHistoryService();
        PlaybackHistory history = service.startPlayback(listener.getId(), song.getId());
        assertThrows(IllegalArgumentException.class, () -> service.updateProgress(other.getId(), history.getId(), 1, false));
        assertThrows(IllegalArgumentException.class, () -> service.updateProgress(listener.getId(), history.getId(), 121, false));
        service.updateProgress(listener.getId(), history.getId(), 120, true);
        PlaybackHistory saved = service.getHistory(listener.getId()).get(0);
        assertEquals(120, saved.getProgressSeconds());
        assertTrue(saved.isCompleted());
        assertThrows(IllegalArgumentException.class, () -> service.deleteEntry(other.getId(), history.getId()));
        service.clearHistory(listener.getId());
        assertTrue(service.getHistory(listener.getId()).isEmpty());
    }
}
