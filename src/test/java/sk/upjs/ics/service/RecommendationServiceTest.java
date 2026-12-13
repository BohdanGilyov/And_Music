package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sk.upjs.ics.model.Song;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationServiceTest extends ServiceTestBase {
    @TempDir Path temp;

    private void makePlayable(Song song, String genre) throws Exception {
        Path path = Files.write(temp.resolve(song.getId() + ".mp3"), AudioStorageServiceTest.mp3Header());
        song.setLocalAudioPath(path.toString());
        if (genre != null) song.setGenreId(factory.getGenreDAO().findByName(genre).getId());
        factory.getSongDAO().update(song);
    }

    @Test void recommendsAllFavoriteGenresAcrossArtistsWithoutLeakingPrivateOrFavoriteSongs() throws Exception {
        var owner = newMusician();
        long listener = newUser().getId();
        var artist = newArtist(owner);
        var other = newArtist(owner);
        var favoriteRock = newSong(owner, artist, true);
        var favoritePop = newSong(owner, artist, true);
        var rock = newSong(owner, other, true);
        var pop = newSong(owner, other, true);
        var jazz = newSong(owner, artist, true);
        var hidden = newSong(owner, artist, false);
        for (Song song : List.of(favoriteRock, rock, hidden)) makePlayable(song, "Rock");
        for (Song song : List.of(favoritePop, pop)) makePlayable(song, "Pop");
        makePlayable(jazz, "Jazz");
        factory.getFavoriteSongService().addFavorite(listener, favoriteRock.getId());
        factory.getFavoriteSongService().addFavorite(listener, favoritePop.getId());
        factory.getPlaybackHistoryService().startPlayback(listener, jazz.getId());
        factory.getPlaybackHistoryService().startPlayback(listener, rock.getId());

        var service = factory.getRecommendationService();
        var results = service.getRecommendations(listener, 100).stream().map(Song::getId).toList();
        assertEquals(2, results.size());
        assertEquals(Set.of(rock.getId(), pop.getId()), Set.copyOf(results));
        assertEquals(1, service.getRecommendations(listener, 1).size());
        assertThrows(IllegalArgumentException.class, () -> service.getRecommendations(listener, 0));
        assertThrows(IllegalArgumentException.class, () -> service.getRecommendations(listener, 101));
    }

    @Test void noKnownGenreFallsBackToPublicPlayableSongsOnly() throws Exception {
        var owner = newMusician();
        long listener = newUser().getId();
        var artist = newArtist(owner);
        var missing = newSong(owner, artist, true);
        missing.setLocalAudioPath(temp.resolve("missing.mp3").toString());
        factory.getSongDAO().update(missing);
        var available = newSong(owner, artist, true);
        makePlayable(available, "Pop");
        var service = factory.getRecommendationService();
        assertEquals(available.getId(), service.getRecommendations(listener, 1).getFirst().getId());
        var favorite = newSong(owner, artist, true);
        makePlayable(favorite, null);
        factory.getFavoriteSongService().addFavorite(listener, favorite.getId());
        var results = service.getRecommendations(listener, 5).stream().map(Song::getId).toList();
        assertEquals(List.of(available.getId()), results);
    }
}
