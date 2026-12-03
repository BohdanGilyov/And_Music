package sk.upjs.ics.DAO;

import sk.upjs.ics.model.Song;
import sk.upjs.ics.model.User;

import java.util.List;

public interface SongDAO {

    Song search (String query);

    Song findById(Long id);

    List<Song> findAllPublic();

    Song findByArtist(String artistName);

    List<Song> findByAlbum(String albumTitle);

    List<Song> findByGenre(String genreName);

    List<Song> findByMood(String moodName);

    Song create(User user) ;

    Song update(User user);

    void delete(Long id);



}
