package sk.upjs.ics.DAO;

import sk.upjs.ics.model.Song;
import java.util.List;

public interface SongDAO {
    List<Song> search(String query);
    Song findById(Long id);
    Song findByJamendoId(long jamendoId);
    List<Song> findAllPublic();
    List<Song> findByArtist(String artistName);
    List<Song> findPublicByAlbumId(long albumId);
    List<Song> findByAlbum(String albumTitle);
    List<Song> findByGenre(String genreName);
    List<Song> findByMood(String moodName);
    // Internal query: the service checks artist ownership before exposing private songs.
    List<Song> findLocalByArtistId(long artistId);
    Song create(Song song);
    Song update(Song song);
    void delete(Long id);
}
