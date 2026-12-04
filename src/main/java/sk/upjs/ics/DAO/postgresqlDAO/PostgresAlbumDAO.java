package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.AlbumDAO;
import sk.upjs.ics.model.Album;
import java.util.List;

public class PostgresAlbumDAO implements AlbumDAO {

    // TODO: implement sql operations using DatabaseConnection.

    @Override
    public Album findById(long id) {
        throw new UnsupportedOperationException("AlbumDAO.findById is not implemented yet");
    }

    @Override
    public Album findByJamendoId(long jamendoId) {
        throw new UnsupportedOperationException("AlbumDAO.findByJamendoId is not implemented yet");
    }

    @Override
    public List<Album> findAll() {
        throw new UnsupportedOperationException("AlbumDAO.findAll is not implemented yet");
    }

    @Override
    public List<Album> findByArtistId(long artistId) {
        throw new UnsupportedOperationException("AlbumDAO.findByArtistId is not implemented yet");
    }

    @Override
    public List<Album> findByTitle(String title) {
        throw new UnsupportedOperationException("AlbumDAO.findByTitle is not implemented yet");
    }

    @Override
    public void create(Album album) {
        throw new UnsupportedOperationException("AlbumDAO.create is not implemented yet");
    }

    @Override
    public void update(Album album) {
        throw new UnsupportedOperationException("AlbumDAO.update is not implemented yet");
    }

    @Override
    public void delete(long id) {
        throw new UnsupportedOperationException("AlbumDAO.delete is not implemented yet");
    }
}