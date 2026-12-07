package sk.upjs.ics.DAO;
import sk.upjs.ics.model.Genre;
import java.util.List;
public interface GenreDAO {
    List<Genre> findAll();
    Genre findById(long id);
    Genre findByName(String name);
}
