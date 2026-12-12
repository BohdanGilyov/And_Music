package sk.upjs.ics.DAO;

import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.Song;

import java.util.List;

public interface PlaylistDAO {

    Playlist findById(long id);
    List<Playlist> findByUserId(long userId);
    List<Playlist> findPublicPlaylists();
    List<Playlist> findByName(String name);

    void create(Playlist playlist);
    void update(Playlist playlist);
    void delete(long id);

    // Пісні у плейлисті
    List<Song> findSongs(long playlistId);
    List<Song> findVisibleSongs(long playlistId, long viewerId);
    boolean addSong(long playlistId, long songId);
    void removeSong(long playlistId, long songId);


}
