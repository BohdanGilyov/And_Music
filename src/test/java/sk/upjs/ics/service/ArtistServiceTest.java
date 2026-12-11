package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
class ArtistServiceTest extends ServiceTestBase {
    @Test
    void testCreateSearchAndUpdate() {
        User user = newMusician();
        Artist artist = newArtist(user);
        ArtistService service = factory.getArtistService();
        assertTrue(service.managesArtist(user.getId(), artist.getId()));
        assertTrue(service.searchArtists(artist.getName()).stream().anyMatch(a -> a.getId().equals(artist.getId())));
        String name = uniqueName();
        service.updateArtist(user.getId(), artist.getId(), name, "Bio");
        assertEquals(name, service.getArtistById(artist.getId()).getName());
    }
    @Test
    void testMultipleManagersAndPermissions() {
        User owner = newMusician();
        User manager = newMusician();
        User listener = newUser();
        Artist artist = newArtist(owner);
        Artist second = newArtist(owner);
        ArtistService service = factory.getArtistService();
        assertEquals(2, service.getManagedArtists(owner.getId()).size());
        assertThrows(IllegalArgumentException.class, () -> service.createArtist(listener.getId(), "Band", null));
        assertThrows(IllegalArgumentException.class, () -> service.updateArtist(manager.getId(), artist.getId(), "No", null));
        service.addManager(owner.getId(), artist.getId(), manager.getId());
        service.addManager(owner.getId(), artist.getId(), manager.getId());
        assertTrue(service.managesArtist(manager.getId(), artist.getId()));
        assertFalse(service.managesArtist(manager.getId(), second.getId()));
        assertEquals(1, service.getManagedArtists(manager.getId()).size());
    }

    @Test
    void deleteRequiresManagementAndRemovesTheCatalog() {
        var owner = newMusician();
        var other = newMusician();
        var artist = newArtist(owner);
        var song = newSong(owner, artist, true);
        var album = factory.getAlbumService().createAlbum(owner.getId(), artist.getId(), "Album", null, null);
        var service = factory.getArtistService();
        assertThrows(IllegalArgumentException.class, () -> service.deleteArtist(other.getId(), artist.getId()));
        assertNotNull(factory.getSongDAO().findById(song.getId()));
        service.deleteArtist(owner.getId(), artist.getId());
        assertNull(service.getArtistById(artist.getId()));
        assertNull(factory.getAlbumDAO().findById(album.getId()));
        assertNull(factory.getSongDAO().findById(song.getId()));
    }
}
