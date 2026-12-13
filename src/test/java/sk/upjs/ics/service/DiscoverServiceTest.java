package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.Song;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DiscoverServiceTest extends ServiceTestBase {
    @Test void localFallbackIsStableAndExcludesPlayedAndFavoriteSongs(@TempDir Path temp) throws Exception {
        var owner = newMusician();
        long listener = newUser().getId();
        var artist = newArtist(owner);
        var played = newSong(owner, artist, true);
        var favorite = newSong(owner, artist, true);
        var fresh = newSong(owner, artist, true);
        var second = newSong(owner, artist, true);
        var hidden = newSong(owner, artist, false);
        for (Song song : List.of(played, favorite, fresh, second, hidden)) {
            song.setLocalAudioPath(Files.createFile(temp.resolve(song.getId() + ".mp3")).toString());
            factory.getSongDAO().update(song);
        }
        factory.getPlaybackHistoryService().startPlayback(listener, played.getId());
        factory.getFavoriteSongService().addFavorite(listener, favorite.getId());
        var service = new DiscoverService(() -> { throw new IllegalStateException("Missing key"); });
        LocalDate day = LocalDate.of(2026, 12, 11);
        var first = service.getDailySelection(listener, day, 20, false);
        assertTrue(first.offline());
        assertEquals(first, service.getDailySelection(listener, day, 20, false));
        var ids = first.tracks().stream().map(SearchResult::songId).toList();
        assertEquals(2, ids.size());
        assertTrue(ids.containsAll(List.of(fresh.getId(), second.getId())));
        assertEquals(first.tracks().subList(0, 1), service.getDailySelection(listener, day, 1, false).tracks());
        assertThrows(IllegalArgumentException.class, () -> service.getDailySelection(listener, 21, false));
        assertThrows(IllegalArgumentException.class, () -> service.getDailySelection(listener, 0, false));
    }
}
