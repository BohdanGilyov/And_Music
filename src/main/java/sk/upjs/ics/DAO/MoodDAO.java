package sk.upjs.ics.DAO;
import sk.upjs.ics.model.Mood;
import java.util.List;
public interface MoodDAO {
    List<Mood> findAll();
    Mood findById(long id);
    Mood findByName(String name);
}
