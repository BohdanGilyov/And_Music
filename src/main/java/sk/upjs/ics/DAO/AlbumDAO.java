package sk.upjs.ics.DAO;

import sk.upjs.ics.model.Album;
import sk.upjs.ics.model.AlbumMatch;
import java.util.List;

public interface AlbumDAO {

    Album findById(long id);

    Album findByJamendoId(long jamendoId);

    List<Album> findAll();

    List<Album> findByArtistId(long artistId);

    List<Album> findByTitle(String title);

    List<AlbumMatch> searchCatalog(String title);

    void create(Album album);

    void update(Album album);

    void delete(long id);

}