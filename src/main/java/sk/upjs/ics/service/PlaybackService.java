package sk.upjs.ics.service;

import sk.upjs.ics.model.PlaybackHistory;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.Song;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.SQLException;

/** Business logic only: no JavaFX or media objects. */
public class PlaybackService {
    private final MusicService music;
    private final SongService songs;
    private final PlaybackHistoryService history;
    private final UserService users;

    public PlaybackService(MusicService music, SongService songs, PlaybackHistoryService history, UserService users) {
        this.music = music;
        this.songs = songs;
        this.history = history;
        this.users = users;
    }

    public record PreparedTrack(long songId, String audioSource, Integer durationSeconds) { }

    // Match prepare(): a stored local path takes priority over an online URL.
    static boolean hasAudio(Song song) {
        String local = song.getLocalAudioPath();
        if (local == null || local.isBlank()) {
            return song.getAudioUrl() != null && !song.getAudioUrl().isBlank();
        }
        try {
            Path path = Path.of(local);
            return Files.isRegularFile(path) && Files.isReadable(path);
        } catch (InvalidPathException | SecurityException invalid) {
            return false;
        }
    }

    public Song resolveSong(long userId, SearchResult result) throws SQLException {
        if (result == null) throw new IllegalArgumentException("Select a track.");
        users.requireActiveUser(userId);
        if (result.songId() != null) return songs.getSongById(userId, result.songId());
        if (result.remoteTrack() == null) throw new IllegalArgumentException("Track is unavailable.");
        long songId = music.importTrack(result.remoteTrack());
        return songs.getSongById(userId, songId);
    }

    public PreparedTrack prepare(long userId, SearchResult result) throws SQLException {
        Song song = resolveSong(userId, result);
        String source = song.getAudioUrl();
        if (song.getLocalAudioPath() != null && !song.getLocalAudioPath().isBlank()) {
            Path path = Path.of(song.getLocalAudioPath()).toAbsolutePath().normalize();
            if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
                throw new IllegalArgumentException("Local audio file is missing or unreadable.");
            }
            source = path.toUri().toString();
        }
        if (source == null || source.isBlank()) throw new IllegalArgumentException("No audio source.");
        return new PreparedTrack(song.getId(), source, song.getDurationSeconds());
    }

    public long start(long userId, PreparedTrack track) {
        PlaybackHistory entry = history.startPlayback(userId, track.songId());
        return entry.getId();
    }

    public void saveProgress(long userId, long historyId, PreparedTrack track,
                             int seconds, boolean completed) {
        int progress = Math.max(0, seconds);
        if (track.durationSeconds() != null) progress = Math.min(progress, track.durationSeconds());
        history.updateProgress(userId, historyId, progress, completed);
    }
}
