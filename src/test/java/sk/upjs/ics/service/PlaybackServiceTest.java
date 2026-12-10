package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.*;

class PlaybackServiceTest extends ServiceTestBase {
    @TempDir Path tempDir;

    private JamendoTrack remote() {
        return new JamendoTrack(ThreadLocalRandom.current().nextLong(1_000_000_000_000L, Long.MAX_VALUE),
                uniqueName(), 90, ThreadLocalRandom.current().nextLong(1_000_000_000_000L, Long.MAX_VALUE),
                "Artist", null, null, null, null, "https://example.com/audio.mp3", null, null);
    }

    @Test void importsTrackAndSavesOneHistoryRow() throws Exception {
        User user = newUser();
        JamendoTrack external = remote();
        PlaybackService service = factory.getPlaybackService();
        var track = service.prepare(user.getId(), SearchResult.remote(external));
        assertEquals(external.audio(), track.audioSource());
        assertEquals(track.songId(), service.prepare(user.getId(), SearchResult.remote(external)).songId());
        assertTrue(factory.getPlaybackHistoryService().getHistory(user.getId()).isEmpty());
        long id = service.start(user.getId(), track);
        service.saveProgress(user.getId(), id, track, 30, false);
        PlaybackHistory entry = factory.getPlaybackHistoryService().getHistory(user.getId()).getFirst();
        assertEquals(30, entry.getProgressSeconds());
        assertFalse(entry.isCompleted());
        service.saveProgress(user.getId(), id, track, 95, true);
        var history = factory.getPlaybackHistoryService().getHistory(user.getId());
        assertEquals(1, history.size());
        assertEquals(90, history.getFirst().getProgressSeconds());
        assertTrue(history.getFirst().isCompleted());
        assertEquals(track.songId(), history.getFirst().getSongId());
    }

    @Test void preparesLocalFileWithoutImport() throws Exception {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Song song = newSong(musician, artist, true);
        Path file = Files.createFile(tempDir.resolve("sample audio.mp3"));
        song.setLocalAudioPath(file.toString());
        song = factory.getSongDAO().update(song);
        var prepared = factory.getPlaybackService().prepare(musician.getId(), SearchResult.local(song, artist.getName(), null));
        assertEquals(song.getId().longValue(), prepared.songId());
        assertEquals(file.toUri().toString(), prepared.audioSource());
        assertNull(factory.getSongDAO().findById(song.getId()).getJamendoId());
    }

    @Test void rejectsMissingLocalFile() {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Song song = newSong(musician, artist, true);
        song.setLocalAudioPath(tempDir.resolve("missing.mp3").toString());
        Song saved = factory.getSongDAO().update(song);
        assertThrows(IllegalArgumentException.class, () -> factory.getPlaybackService().prepare(
                musician.getId(), SearchResult.local(saved, artist.getName(), null)));
        assertTrue(factory.getPlaybackHistoryService().getHistory(musician.getId()).isEmpty());
    }

    @Test void privateSongCannotBePlayedByAnotherUser() {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Song song = newSong(musician, artist, false);
        User other = newUser();
        assertThrows(IllegalArgumentException.class, () -> factory.getPlaybackService().prepare(
                other.getId(), SearchResult.local(song, artist.getName(), null)));
    }

    @Test void historyCannotBeUpdatedByAnotherUser() throws Exception {
        User owner = newUser();
        User other = newUser();
        PlaybackService service = factory.getPlaybackService();
        var track = service.prepare(owner.getId(), SearchResult.remote(remote()));
        long historyId = service.start(owner.getId(), track);
        assertThrows(IllegalArgumentException.class, () -> service.saveProgress(other.getId(), historyId, track, 20, false));
    }
}
