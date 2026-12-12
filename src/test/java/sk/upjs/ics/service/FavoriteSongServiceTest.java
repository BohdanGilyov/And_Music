package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
class FavoriteSongServiceTest extends ServiceTestBase {
    @Test
    void testAddRemoveAndVisibility() {
        User artistUser = newMusician();
        User listener = newUser();
        Artist artist = newArtist(artistUser);
        Song song = newSong(artistUser, artist, true);
        FavoriteSongService service = factory.getFavoriteSongService();
        service.addFavorite(listener.getId(), song.getId());
        service.addFavorite(listener.getId(), song.getId());
        assertTrue(service.isFavorite(listener.getId(), song.getId()));
        assertEquals(1, service.getFavorites(listener.getId()).size());
        factory.getSongService().updateSong(artistUser.getId(), song.getId(), song.getTitle(), null, null, null, false);
        assertTrue(service.getFavorites(listener.getId()).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.addFavorite(listener.getId(), song.getId()));
        service.removeFavorite(listener.getId(), song.getId());
        assertFalse(factory.getFavoriteSongDAO().isFavorite(listener.getId(), song.getId()));
    }

    @Test void hiddenFavoriteRemainsVisibleOnlyToManager() {
        var owner = newMusician();
        var listener = newUser();
        var artist = newArtist(owner);
        var song = newSong(owner, artist, true);
        var favorites = factory.getFavoriteSongService();
        favorites.addFavorite(listener.getId(), song.getId());
        favorites.addFavorite(owner.getId(), song.getId());
        song.setPublic(false);
        factory.getSongDAO().update(song);
        assertTrue(favorites.getFavorites(listener.getId()).isEmpty());
        assertEquals(song.getId(), favorites.getFavorites(owner.getId()).getFirst().getId());
    }
}
