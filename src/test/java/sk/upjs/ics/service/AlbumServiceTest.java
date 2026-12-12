package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;

class AlbumServiceTest extends ServiceTestBase {
    @Test
    void testAlbumLifecycle() {
        User owner = newMusician();
        Artist artist = newArtist(owner);
        AlbumService service = factory.getAlbumService();
        String name = uniqueName();
        Album album = service.createAlbum(owner.getId(), artist.getId(), name, LocalDate.of(2026, 1, 1), null);
        assertNotNull(album.getId());
        assertTrue(service.searchAlbums(name).stream().anyMatch(a -> a.getId().equals(album.getId())));
        service.updateAlbum(owner.getId(), album.getId(), "New title", null, null);
        assertEquals("New title", service.getAlbumById(album.getId()).getTitle());
        service.deleteAlbum(owner.getId(), album.getId());
        assertNull(service.getAlbumById(album.getId()));
    }
    @Test
    void testAlbumPermission() {
        User owner = newMusician();
        User other = newMusician();
        Artist artist = newArtist(owner);
        AlbumService service = factory.getAlbumService();
        assertThrows(IllegalArgumentException.class, () -> service.createAlbum(other.getId(), artist.getId(), "Album", null, null));
        assertThrows(IllegalArgumentException.class, () -> service.createAlbum(owner.getId(), artist.getId(), "", null, null));
    }

    @Test void catalogSearchIncludesArtistAndPreservesAlbumIdentity() {
        var owner = newMusician();
        var artist = newArtist(owner);
        String title = uniqueName();
        var album = factory.getAlbumService().createAlbum(owner.getId(), artist.getId(), title, null, null);
        var matches = factory.getAlbumDAO().searchCatalog(title.toUpperCase(java.util.Locale.ROOT));
        assertEquals(java.util.List.of(new AlbumMatch(album.getId(), null, title, artist.getName())), matches);
    }
}
