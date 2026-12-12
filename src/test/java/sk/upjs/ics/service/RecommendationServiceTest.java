package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import sk.upjs.ics.model.Song;
import static org.junit.jupiter.api.Assertions.*;

class RecommendationServiceTest extends ServiceTestBase {
    @TempDir Path temp;

    private void makePlayable(Song song) throws Exception {
        Path path = Files.write(temp.resolve(song.getId() + ".mp3"), AudioStorageServiceTest.mp3Header());
        song.setLocalAudioPath(path.toString());
        factory.getSongDAO().update(song);
    }

    @Test void favoritesInfluenceRankingAndPrivateSongsAreExcluded() throws Exception {
        var owner = newMusician();
        var listener = newUser();
        var preferred = newArtist(owner);
        var other = newArtist(owner);
        var favorite = newSong(owner, preferred, true);
        var related = newSong(owner, preferred, true);
        var unrelated = newSong(owner, other, true);
        var hidden = newSong(owner, preferred, false);
        for (Song song : java.util.List.of(favorite, related, unrelated, hidden)) makePlayable(song);
        factory.getFavoriteSongService().addFavorite(listener.getId(), favorite.getId());
        var results = factory.getRecommendationService().getRecommendations(listener.getId(), 100)
                .stream().map(Song::getId).toList();
        assertFalse(results.contains(favorite.getId()));
        assertFalse(results.contains(hidden.getId()));
        assertTrue(results.contains(related.getId()));
        assertTrue(results.contains(unrelated.getId()));
        assertTrue(results.indexOf(related.getId()) < results.indexOf(unrelated.getId()));
        assertThrows(IllegalArgumentException.class,
                () -> factory.getRecommendationService().getRecommendations(listener.getId(), 0));
    }

    @Test void unreadableTracksDoNotUseUpTheLimit() throws Exception {
        var owner = newMusician();
        var artist = newArtist(owner);
        var missing = newSong(owner, artist, true);
        missing.setLocalAudioPath(temp.resolve("missing.mp3").toString());
        factory.getSongDAO().update(missing);
        var available = newSong(owner, artist, true);
        makePlayable(available);
        var results = factory.getRecommendationService().getRecommendations(newUser().getId(), 1);
        assertEquals(available.getId(), results.getFirst().getId());
    }
}
