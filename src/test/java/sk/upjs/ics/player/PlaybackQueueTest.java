package sk.upjs.ics.player;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.SearchResult;
import java.util.List;
import java.util.Random;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class PlaybackQueueTest {
    private SearchResult track(long id) {
        return new SearchResult(id, null, null, "Track " + id, "Artist", null, 120, true, null);
    }
    @Test void normalAndManualNavigation() {
        var a = track(1); var b = track(2); var c = track(3);
        var q = new PlaybackQueue();
        q.start(b, List.of(a,b,c), true);
        assertEquals(a, q.previous());
        assertEquals(b, q.next(false));
        assertEquals(c, q.next(true));
        assertNull(q.next(true));
    }
    @Test void repeatOneAndPlaylist() {
        var a = track(1); var b = track(2);
        var q = new PlaybackQueue();
        q.start(a, List.of(a,b), true);
        assertEquals(PlaybackQueue.Mode.ONE, q.cycleMode());
        assertEquals(a, q.next(true));
        assertEquals(b, q.next(false));
        assertEquals(PlaybackQueue.Mode.ALL, q.cycleMode());
        assertEquals(a, q.next(true));
        assertEquals(b, q.previous());
    }
    @Test void shuffleVisitsEverySongAndDoesNotRepeatAtCycleBoundary() {
        var a = track(1); var b = track(2); var c = track(3); var d = track(4);
        var q = new PlaybackQueue(new Random(5));
        q.start(b, List.of(a,b,c,d), true);
        q.cycleMode(); q.cycleMode(); q.cycleMode();
        var seen = new HashSet<SearchResult>();
        seen.add(q.current());
        for (int i=0;i<3;i++) assertTrue(seen.add(q.next(true)));
        assertEquals(4, seen.size());
        var last = q.current();
        assertNotEquals(last, q.next(true));
    }
    @Test void singleTrackCannotEnterPlaylistModes() {
        var a = track(1); var q = new PlaybackQueue();
        q.start(a, List.of(a), false);
        assertEquals(PlaybackQueue.Mode.ONE, q.cycleMode());
        assertEquals(a, q.next(true));
        assertEquals(PlaybackQueue.Mode.OFF, q.cycleMode());
        assertNull(q.next(true));
    }
}
