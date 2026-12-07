package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
import sk.upjs.ics.api.JamendoTrack;
import java.util.concurrent.ThreadLocalRandom;

class MusicServiceTest extends ServiceTestBase {
    @Test
    void testImportWithoutNetwork() throws Exception {
        MusicService service = new MusicService(null, factory.getJamendoImportDAO());
        long trackId = ThreadLocalRandom.current().nextLong(1_000_000_000_000L, Long.MAX_VALUE);
        long artistId = ThreadLocalRandom.current().nextLong(1_000_000_000_000L, Long.MAX_VALUE);
        JamendoTrack track = new JamendoTrack(trackId, "Test track", 90, artistId, "Test artist", null, null,
                null, null, "https://example.com/audio", null, null);
        Song song = service.importSong(track);
        assertEquals(trackId, song.getJamendoId().longValue());
        assertEquals(song.getId(), service.importSong(track).getId());
        assertThrows(IllegalArgumentException.class, () -> service.importTrack(null));
    }
}
