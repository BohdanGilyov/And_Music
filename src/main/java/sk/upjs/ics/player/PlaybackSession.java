package sk.upjs.ics.player;

import javafx.scene.image.Image;
import javafx.scene.media.MediaPlayer;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.service.PlaybackService;
import sk.upjs.ics.service.PlaybackService.PreparedTrack;

import java.sql.SQLException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Records the listening history of the current track from JavaFX media events. */
public final class PlaybackSession implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(PlaybackSession.class.getName());
    private final AudioPlayer player = new AudioPlayer();
    private final PlaybackService service;
    private Consumer<String> status;
    private Runnable historyChanged;
    private String statusKey = "state.ready";
    private Runnable onFinished = () -> {};
    private Runnable onFailed = () -> {};
    private Session current;
    private enum TrackEnd { FINISHED, FAILED }
    private TrackEnd pendingEnd;
    private boolean closed;

    private static final class Session {
        final long userId;
        final PreparedTrack track;
        Long historyId;
        boolean started;
        boolean skippedForward;
        long lastSavedAt;
        int lastSavedSeconds = -1;
        Session(long userId, PreparedTrack track) { this.userId = userId; this.track = track; }
    }

    public PlaybackSession(PlaybackService service, Consumer<String> status) {
        this(service, status, () -> {});
    }

    public PlaybackSession(PlaybackService service, Consumer<String> status, Runnable historyChanged) {
        this.historyChanged = historyChanged;
        this.service = service;
        this.status = status;
        player.setErrorHandler(this::failed);
    }

    // A translated view can take over the same player and history entry.
    public void attachView(Consumer<String> status, Runnable historyChanged, Runnable onFinished, Runnable onFailed) {
        this.onFailed = onFailed;
        this.status = status;
        this.historyChanged = historyChanged;
        setOnFinished(onFinished);
        showStatus(statusKey);
    }

    private void failed(Throwable error) {
        if (closed) return;
        finish(false);
        LOG.log(Level.WARNING, "Playback failed", error);
        showStatus("player.failed");
        pendingEnd = TrackEnd.FAILED;
    }

    private void showStatus(String key) {
        statusKey = key;
        status.accept(sk.upjs.ics.ui.UiText.text(key));
    }

    public void play(long userId, SearchResult result) {
        if (closed) return;
        stop();
        showStatus("player.loading");
        try {
            PreparedTrack track = service.prepare(userId, result);
            Session session = new Session(userId, track);
            current = session;
            player.play(track.audioSource(), () -> started(session), () -> ended(session));
        } catch (SQLException | RuntimeException error) {
            failed(error);
            player.stop();
        }
    }

    private void ended(Session session) {
        if (current != session) return;
        finish(!session.skippedForward);
        showStatus("player.finished");
        pendingEnd = TrackEnd.FINISHED;
    }

    private void started(Session session) {
        if (current != session) return;
        showStatus("player.playing");
        if (session.started) return; // resume does not create another history row
        session.started = true;
        session.lastSavedAt = System.nanoTime();
        try {
            session.historyId = service.start(session.userId, session.track);
        } catch (RuntimeException error) {
            reportHistoryError(error);
            return;
        }
        historyChanged.run();
    }

    public void tick() {
        if (closed) return;
        // Advance once per timer tick, after MediaPlayer has released the old track.
        // This also avoids recursion when several files are missing in a row.
        if (pendingEnd != null) {
            TrackEnd end = pendingEnd;
            pendingEnd = null;
            if (end == TrackEnd.FINISHED) onFinished.run();
            else onFailed.run();
            return;
        }
        Session session = current;
        if (session != null && session.started && player.isPlaying()
                && System.nanoTime() - session.lastSavedAt >= 5_000_000_000L) {
            save(session, false, false);
        }
    }

    private void save(Session session, boolean completed, boolean force) {
        if (session.historyId == null) return;
        double position = completed ? Math.max(player.getDurationSeconds(), player.getCurrentTimeSeconds())
                : player.getCurrentTimeSeconds();
        int seconds = (int) Math.floor(position);
        session.lastSavedAt = System.nanoTime();
        if (!force && seconds == session.lastSavedSeconds) return;
        try {
            service.saveProgress(session.userId, session.historyId, session.track, seconds, completed);
            session.lastSavedSeconds = seconds;
        } catch (RuntimeException error) {
            reportHistoryError(error);
        }
    }

    private void reportHistoryError(RuntimeException error) {
        LOG.log(Level.WARNING, "Could not save listening history", error);
        if (!closed) showStatus("player.historyFailed");
    }

    private void finish(boolean completed) {
        Session session = current;
        if (session != null) {
            save(session, completed, true);
            current = null;
        }
    }

    public void stop() {
        pendingEnd = null;
        finish(false);
        player.stop();
        showStatus("player.stopped");
    }
    public void togglePlayPause() {
        if (player.isPlaying()) {
            if (current != null) save(current, false, true);
            player.pause();
            showStatus("player.paused");
        } else if (player.hasTrack()) player.resume();
    }
    public void seek(double seconds) {
        if (current == null || player.getDurationSeconds() <= 0) return;
        // Conservatively do not mark a track fully listened after a forward seek.
        if (seconds > player.getCurrentTimeSeconds() + 0.1) current.skippedForward = true;
        player.seek(seconds);
    }
    public void setOnFinished(Runnable callback) { onFinished = java.util.Objects.requireNonNull(callback); }
    public Long songId() { return current == null ? null : current.track.songId(); }
    public void setVolume(double volume) { player.setVolume(volume); }
    public double position() { return player.getCurrentTimeSeconds(); }
    public double duration() { return player.getDurationSeconds(); }
    public boolean isPlaying() { return player.isPlaying(); }
    public boolean canPause() { return player.hasTrack() && (player.getStatus() == MediaPlayer.Status.PLAYING
            || player.getStatus() == MediaPlayer.Status.PAUSED); }
    public Image embeddedCover() { return player.embeddedCover(); }
    public boolean hasTrack() { return player.hasTrack(); }

    @Override public void close() {
        if (closed) return;
        closed = true;
        stop();
    }
}
