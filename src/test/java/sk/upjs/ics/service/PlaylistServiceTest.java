package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
class PlaylistServiceTest extends ServiceTestBase {
    @Test
    void testOwnerAndPublicVisibility() {
        User owner = newUser();
        User other = newUser();
        PlaylistService service = factory.getPlaylistService();
        Playlist playlist = service.createPlaylist(owner.getId(), " " + uniqueName() + " ");
        assertFalse(playlist.isPublic());
        assertThrows(IllegalArgumentException.class, () -> service.getPlaylistSongs(other.getId(), playlist.getId()));
        assertThrows(IllegalArgumentException.class, () -> service.deletePlaylist(other.getId(), playlist.getId()));
        assertThrows(IllegalArgumentException.class, () -> service.updatePlaylist(other.getId(), playlist.getId(), "No", true));
        service.updatePlaylist(owner.getId(), playlist.getId(), playlist.getName(), true);
        assertTrue(service.getPlaylistSongs(other.getId(), playlist.getId()).isEmpty());
        assertEquals(1, service.searchOtherPublicPlaylists(other.getId(), playlist.getName()).size());
        assertTrue(service.searchOtherPublicPlaylists(owner.getId(), playlist.getName()).isEmpty());
        assertTrue(service.searchPlaylists(playlist.getName()).stream().anyMatch(p -> p.getId().equals(playlist.getId())));
    }
    @Test
    void testAddRemoveAndHidePrivateSong() {
        User owner = newMusician();
        User other = newUser();
        Artist artist = newArtist(owner);
        Song publicSong = newSong(owner, artist, true);
        Song privateSong = newSong(owner, artist, false);
        PlaylistService service = factory.getPlaylistService();
        Playlist playlist = service.createPlaylist(owner.getId(), uniqueName());
        service.addSong(owner.getId(), playlist.getId(), publicSong.getId());
        service.addSong(owner.getId(), playlist.getId(), publicSong.getId());
        service.addSong(owner.getId(), playlist.getId(), privateSong.getId());
        assertEquals(2, service.getPlaylistSongs(owner.getId(), playlist.getId()).size());
        service.updatePlaylist(owner.getId(), playlist.getId(), playlist.getName(), true);
        assertEquals(1, service.getPlaylistSongs(other.getId(), playlist.getId()).size());
        assertThrows(IllegalArgumentException.class, () -> service.removeSong(other.getId(), playlist.getId(), publicSong.getId()));
        service.removeSong(owner.getId(), playlist.getId(), publicSong.getId());
        assertTrue(service.getPlaylistSongs(other.getId(), playlist.getId()).isEmpty());
        service.deletePlaylist(owner.getId(), playlist.getId());
        assertNull(factory.getPlaylistDAO().findById(playlist.getId()));
    }

    @Test
    void addSongToPlaylistChecksOwnershipAndSongAccess() {
        User owner = newMusician();
        Artist artist = newArtist(owner);
        Song song = newSong(owner, artist, true);
        PlaylistService service = factory.getPlaylistService();
        Playlist playlist = service.createPlaylist(owner.getId(), uniqueName());

        assertTrue(service.addSong(owner.getId(), playlist.getId(), song.getId()));
        assertFalse(service.addSong(owner.getId(), playlist.getId(), song.getId()));

        assertEquals(1, service.getPlaylistSongs(owner.getId(), playlist.getId()).size());
    }
}
