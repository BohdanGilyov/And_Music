package sk.upjs.ics.DAO;

import sk.upjs.ics.model.Artist;
import java.util.List;

public interface ArtistDAO {

    Artist findById(long id);

    Artist findByJamendoId(long jamendoId);

    List<Artist> findAll();

    List<Artist> findByName(String name);

    void create(Artist artist);

    void update(Artist artist);

    boolean lockManagedArtist(long userId, long artistId);
    void delete(long id);

    List<Artist> findByUserId(long userId);

    void addArtistToUser(long userId, long artistId);

    void removeArtistFromUser(long userId, long artistId);

}