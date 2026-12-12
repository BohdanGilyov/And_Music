package sk.upjs.ics.DAO;

import sk.upjs.ics.model.Song;
import java.util.List;

public interface SongDAO {
    record Details(Song song, String artist, String album, String albumCover) { }

    List<Song> search(String query);
    List<Details> searchWithDetails(String query, Long genreId, Long moodId);
    List<Details> findDetailsByJamendoIds(List<Long> ids);
    List<Details> findDetailsByIds(List<Long> ids);
    Song findByIdForUpdate(long id);
    Song findById(Long id);
    Song findByJamendoId(long jamendoId);
    // Internal lookup includes private songs so Discover cannot reveal them as remote results.
    default List<Song> findByJamendoIds(List<Long> ids) {
        return ids.stream().distinct().map(this::findByJamendoId).filter(java.util.Objects::nonNull).toList();
    }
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
