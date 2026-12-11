package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.Song;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class DiscoverServiceTest extends ServiceTestBase {
    @Test void dailyResultsAreStableAndExcludePlayedAndFavoriteSongs() {
        var owner = newMusician();
        var listener = newUser();
        var artist = newArtist(owner);
        var played = newSong(owner, artist, true);
        var favorite = newSong(owner, artist, true);
        var fresh = newSong(owner, artist, true);
        var hidden = newSong(owner, artist, false);
        factory.getPlaybackHistoryService().startPlayback(listener.getId(), played.getId());
        factory.getFavoriteSongService().addFavorite(listener.getId(), favorite.getId());
        var service = factory.getDiscoverService();
        LocalDate day = LocalDate.of(2026, 12, 11);
        var first = service.getDailySongs(listener.getId(), day, 100).stream().map(Song::getId).toList();
        var again = service.getDailySongs(listener.getId(), day, 100).stream().map(Song::getId).toList();
        assertEquals(first, again);
        assertTrue(first.contains(fresh.getId()));
        assertFalse(first.contains(played.getId()));
        assertFalse(first.contains(favorite.getId()));
        assertFalse(first.contains(hidden.getId()));
        assertTrue(service.getDailySongs(listener.getId(), day, 1).size() <= 1);
    }
}
