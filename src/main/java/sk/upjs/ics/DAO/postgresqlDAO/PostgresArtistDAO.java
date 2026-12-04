package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.ArtistDAO;
import sk.upjs.ics.model.Artist;

import java.util.List;

public class PostgresArtistDAO implements ArtistDAO {
    //todo implement methods for ArtistDAO interface using PostgreSQL database
    @Override
    public Artist findById(long id) {
        return null;
    }

    @Override
    public List<Artist> findAll() {
        return List.of();
    }

    @Override
    public List<Artist> findByName(String name) {
        return List.of();
    }

    @Override
    public void create(Artist artist) {

    }

    @Override
    public void update(Artist artist) {

    }

    @Override
    public void delete(long id) {

    }

    @Override
    public List<Artist> findByUserId(long userId) {
        return List.of();
    }

    @Override
    public void addArtistToUser(long userId, long artistId) {

    }

    @Override
    public void removeArtistFromUser(long userId, long artistId) {

    }
}
