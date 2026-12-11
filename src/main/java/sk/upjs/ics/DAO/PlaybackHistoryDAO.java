package sk.upjs.ics.DAO;
import sk.upjs.ics.model.PlaybackHistory;
import sk.upjs.ics.model.Song;
import java.util.List;
public interface PlaybackHistoryDAO {
    PlaybackHistory add(long userId, long songId);
    PlaybackHistory findById(long id);
    List<PlaybackHistory> findByUserId(long userId);
    List<Song> recentSongs(long userId, int limit);
    void updateProgress(long id, int progressSeconds, boolean completed);
    void delete(long id);
    void clear(long userId);
}
