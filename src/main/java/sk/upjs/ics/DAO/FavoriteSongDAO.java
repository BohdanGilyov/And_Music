package sk.upjs.ics.DAO;
import sk.upjs.ics.model.Song;
import java.util.List;
public interface FavoriteSongDAO {
    List<Song> findByUserId(long userId);
    List<Song> findVisibleByUserId(long userId);
    boolean isFavorite(long userId, long songId);
    void add(long userId, long songId);
    void remove(long userId, long songId);
}
