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

    @Test
    void recentTracksAreDistinctOrderedAndVisible() {
        var owner = newMusician();
        var listener = newUser();
        var artist = newArtist(owner);
        var first = newSong(owner, artist, true);
        var second = newSong(owner, artist, true);
        var hidden = newSong(owner, artist, true);
        var history = factory.getPlaybackHistoryService();
        for (Song song : java.util.List.of(first, second, first, hidden))
            history.startPlayback(listener.getId(), song.getId());
        factory.getSongService().updateSong(owner.getId(), hidden.getId(), hidden.getTitle(), null, null, null, false);
        assertEquals(java.util.List.of(first.getId(), second.getId()),
                history.recentSongs(listener.getId(), 5).stream().map(Song::getId).toList());
        assertTrue(history.recentSongs(owner.getId(), 5).isEmpty());
    }
}
