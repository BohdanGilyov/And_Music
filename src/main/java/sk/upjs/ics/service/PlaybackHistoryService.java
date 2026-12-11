package sk.upjs.ics.service;

import sk.upjs.ics.DAO.PlaybackHistoryDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.PlaybackHistory;
import sk.upjs.ics.model.Song;
import java.util.List;

public class PlaybackHistoryService {
    private final PlaybackHistoryDAO historyDAO = Factory.INSTANCE.getPlaybackHistoryDAO();
    private final UserService userService = Factory.INSTANCE.getUserService();
    private final SongService songService = Factory.INSTANCE.getSongService();

    public PlaybackHistory startPlayback(long userId, long songId) {
        songService.getSongById(userId, songId);
        return historyDAO.add(userId, songId);
    }
    public List<PlaybackHistory> getHistory(long userId) {
        userService.requireActiveUser(userId);
        return historyDAO.findByUserId(userId);
    }
    public List<Song> recentSongs(long userId, int limit) {
        userService.requireActiveUser(userId);
        return historyDAO.recentSongs(userId, limit);
    }
    public void updateProgress(long userId, long historyId, int seconds, boolean completed) {
        PlaybackHistory entry = requireOwnedEntry(userId, historyId);
        Song song = songService.getSongById(userId, entry.getSongId());
        if (seconds < 0 || (song.getDurationSeconds() != null && seconds > song.getDurationSeconds())) {
            throw new IllegalArgumentException("Invalid playback progress.");
        }
        historyDAO.updateProgress(historyId, seconds, completed);
    }
    public void deleteEntry(long userId, long historyId) {
        requireOwnedEntry(userId, historyId);
        historyDAO.delete(historyId);
    }
    public void clearHistory(long userId) {
        userService.requireActiveUser(userId);
        historyDAO.clear(userId);
    }
    private PlaybackHistory requireOwnedEntry(long userId, long historyId) {
        userService.requireActiveUser(userId);
        PlaybackHistory entry = historyDAO.findById(historyId);
        if (entry == null || entry.getUserId() != userId) {
            throw new IllegalArgumentException("History entry is not owned by this user.");
        }
        return entry;
    }
}
