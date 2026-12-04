package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.ArtistDAO;
import sk.upjs.ics.model.Artist;
import java.util.List;

public class PostgresArtistDAO implements ArtistDAO {

    // TODO: implement sql operations using DatabaseConnection.

    @Override
    public Artist findById(long id) {
        throw new UnsupportedOperationException("ArtistDAO.findById is not implemented yet");
    }

    @Override
    public Artist findByJamendoId(long jamendoId) {
        throw new UnsupportedOperationException("ArtistDAO.findByJamendoId is not implemented yet");
    }

    @Override
    public List<Artist> findAll() {
        throw new UnsupportedOperationException("ArtistDAO.findAll is not implemented yet");
    }

    @Override
    public List<Artist> findByName(String name) {
        throw new UnsupportedOperationException("ArtistDAO.findByName is not implemented yet");
    }

    @Override
    public void create(Artist artist) {
        throw new UnsupportedOperationException("ArtistDAO.create is not implemented yet");
    }

    @Override
    public void update(Artist artist) {
        throw new UnsupportedOperationException("ArtistDAO.update is not implemented yet");
    }

    @Override
    public void delete(long id) {
        throw new UnsupportedOperationException("ArtistDAO.delete is not implemented yet");
    }

    @Override
    public List<Artist> findByUserId(long userId) {
        throw new UnsupportedOperationException("ArtistDAO.findByUserId is not implemented yet");
    }

    @Override
    public void addArtistToUser(long userId, long artistId) {
        throw new UnsupportedOperationException("ArtistDAO.addArtistToUser is not implemented yet");
    }

    @Override
    public void removeArtistFromUser(long userId, long artistId) {
        throw new UnsupportedOperationException("ArtistDAO.removeArtistFromUser is not implemented yet");
    }
}