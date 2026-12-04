package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.SongDAO;
import sk.upjs.ics.model.Song;
import java.util.List;

public class PostgresSongDAO implements SongDAO {

    // TODO: implement sql operations using DatabaseConnection.

    @Override
    public List<Song> search(String query) {
        throw new UnsupportedOperationException("SongDAO.search is not implemented yet");
    }

    @Override
    public Song findById(Long id) {
        throw new UnsupportedOperationException("SongDAO.findById is not implemented yet");
    }

    @Override
    public Song findByJamendoId(long jamendoId) {
        throw new UnsupportedOperationException("SongDAO.findByJamendoId is not implemented yet");
    }

    @Override
    public List<Song> findAllPublic() {
        throw new UnsupportedOperationException("SongDAO.findAllPublic is not implemented yet");
    }

    @Override
    public List<Song> findByArtist(String artistName) {
        throw new UnsupportedOperationException("SongDAO.findByArtist is not implemented yet");
    }

    @Override
    public List<Song> findByAlbum(String albumTitle) {
        throw new UnsupportedOperationException("SongDAO.findByAlbum is not implemented yet");
    }

    @Override
    public List<Song> findByGenre(String genreName) {
        throw new UnsupportedOperationException("SongDAO.findByGenre is not implemented yet");
    }

    @Override
    public List<Song> findByMood(String moodName) {
        throw new UnsupportedOperationException("SongDAO.findByMood is not implemented yet");
    }

    @Override
    public Song create(Song song) {
        throw new UnsupportedOperationException("SongDAO.create is not implemented yet");
    }

    @Override
    public Song update(Song song) {
        throw new UnsupportedOperationException("SongDAO.update is not implemented yet");
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("SongDAO.delete is not implemented yet");
    }
}