package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.SongDAO;
import sk.upjs.ics.model.Song;
import sk.upjs.ics.model.User;

import java.util.List;

public class PostgresSongDAO implements SongDAO {


    //todo: implement methods for PostgresSongDAO
    @Override
    public Song search(String query) {
        return null;
    }

    @Override
    public Song findById(Long id) {
        return null;
    }

    @Override
    public List<Song> findAllPublic() {
        return List.of();
    }

    @Override
    public Song findByArtist(String artistName) {
        return null;
    }

    @Override
    public List<Song> findByAlbum(String albumTitle) {
        return List.of();
    }

    @Override
    public List<Song> findByGenre(String genreName) {
        return List.of();
    }

    @Override
    public List<Song> findByMood(String moodName) {
        return List.of();
    }

    @Override
    public Song create(User user) {
        return null;
    }

    @Override
    public Song update(User user) {
        return null;
    }

    @Override
    public void delete(Long id) {

    }
}
