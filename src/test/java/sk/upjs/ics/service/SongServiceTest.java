package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
class SongServiceTest extends ServiceTestBase {
    @Test
    void testVisibilityAndSearch() {
        User owner = newMusician();
        User listener = newUser();
        Artist artist = newArtist(owner);
        Song song = newSong(owner, artist, false);
        SongService service = factory.getSongService();
        assertEquals(song.getId(), service.getSongById(owner.getId(), song.getId()).getId());
        assertThrows(IllegalArgumentException.class, () -> service.getSongById(listener.getId(), song.getId()));
        assertTrue(service.searchSongs(song.getTitle()).isEmpty());
        service.updateSong(owner.getId(), song.getId(), song.getTitle(), null, null, null, true);
        assertEquals(song.getId(), service.getSongById(listener.getId(), song.getId()).getId());
        assertTrue(service.searchSongs(song.getTitle()).stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertThrows(IllegalArgumentException.class, () -> service.deleteSong(listener.getId(), song.getId()));
        service.deleteSong(owner.getId(), song.getId());
        assertNull(factory.getSongDAO().findById(song.getId()));
    }
    @Test
    void testAlbumMustBelongToArtist() {
        User owner = newMusician();
        Artist first = newArtist(owner);
        Artist second = newArtist(owner);
        Song song = newSong(owner, first, true);
        Album album = factory.getAlbumService().createAlbum(owner.getId(), second.getId(), "Album", null, null);
        assertThrows(IllegalArgumentException.class, () -> factory.getSongService().updateSong(owner.getId(), song.getId(), "Title", album.getId(), null, null, true));
        assertNull(factory.getSongDAO().findById(song.getId()).getAlbumId());
    }
    @Test
    void testGenreMoodAndInvalidMetadata() {
        User owner = newMusician();
        Artist artist = newArtist(owner);
        Song song = newSong(owner, artist, true);
        SongService service = factory.getSongService();
        Genre genre = factory.getGenreDAO().findByName("Rock");
        Mood mood = factory.getMoodDAO().findByName("Happy");
        service.updateSong(owner.getId(), song.getId(), song.getTitle(), null, genre.getId(), mood.getId(), true);
        assertTrue(service.findByGenre("rock").stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertTrue(service.findByMood("happy").stream().anyMatch(s -> s.getId().equals(song.getId())));
        assertThrows(IllegalArgumentException.class, () -> service.updateSong(owner.getId(), song.getId(), " ", null, null, null, true));
        assertThrows(IllegalArgumentException.class, () -> service.updateSong(owner.getId(), song.getId(), "Title", null, -1L, null, true));
    }
}
