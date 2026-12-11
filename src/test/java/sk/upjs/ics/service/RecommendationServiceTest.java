package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.Song;
import static org.junit.jupiter.api.Assertions.*;

class RecommendationServiceTest extends ServiceTestBase {
    @Test void favoritesInfluenceRankingAndPrivateSongsAreExcluded() {
        var owner = newMusician();
        var listener = newUser();
        var preferred = newArtist(owner);
        var other = newArtist(owner);
        var favorite = newSong(owner, preferred, true);
        var related = newSong(owner, preferred, true);
        var unrelated = newSong(owner, other, true);
        var hidden = newSong(owner, preferred, false);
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
}
