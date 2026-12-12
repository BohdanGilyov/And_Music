package sk.upjs.ics.player;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.media.MediaPlayer;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.service.PlaybackService;
import sk.upjs.ics.service.PlaybackService.PreparedTrack;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Connects FX player events to the database using one ordered worker. */
public final class PlaybackSession implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(PlaybackSession.class.getName());
    private final AudioPlayer player = new AudioPlayer();
    private final PlaybackService service;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "playback-database");
        thread.setDaemon(false); // allow the final queued progress write to finish on exit
        return thread;
    });
    private Consumer<String> status;
    private Runnable historyChanged;
    private String statusKey = "state.ready";
    private Runnable onFinished = () -> {};
    private Session current;
    private long request;
    private boolean loading;
    private boolean closed;

    private static final class Session {
        final long userId;
        final PreparedTrack track;
        // historyId is accessed only on the database worker.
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
        player.setErrorHandler(error -> {
            finish(false);
            LOG.log(Level.WARNING, "Playback failed", error);
            showStatus("player.failed");
        });
    }

    // A translated view can take over the same player, worker and history entry.
    public void attachView(Consumer<String> status, Runnable historyChanged, Runnable onFinished) {
        this.status = status;
        this.historyChanged = historyChanged;
        setOnFinished(onFinished);
        showStatus(statusKey);
    }

    private void showStatus(String key) {
        statusKey = key;
        status.accept(sk.upjs.ics.ui.UiText.text(key));
    }

    // Public methods are called on the FX thread. Database operations run on the worker.
    public void play(long userId, SearchResult result) {
        if (closed) return;
        stop();
        long ticket = request;
        loading = true;
        showStatus("player.loading");
        worker.execute(() -> {
            try {
                PreparedTrack track = service.prepare(userId, result);
                Platform.runLater(() -> {
                    if (closed || ticket != request) return;
                    loading = false;
                    Session session = new Session(userId, track);
                    current = session;
                    try {
                        player.play(track.audioSource(), () -> started(session), () -> {
                            if (current == session) {
                                finish(!session.skippedForward);
                                showStatus("player.finished");
                                long endedRequest = request;
                                Platform.runLater(() -> {
                                    if (!closed && request == endedRequest) onFinished.run();
                                });
                            }
                        });
                    } catch (RuntimeException error) {
                        finish(false);
                        player.stop();
                        LOG.log(Level.WARNING, "Playback failed", error);
                        showStatus("player.failed");
                    }
                });
            } catch (Exception error) {
                Platform.runLater(() -> {
                    if (!closed && ticket == request) {
                        loading = false;
                        LOG.log(Level.WARNING, "Playback failed", error);
                        showStatus("player.failed");
                    }
                });
            }
        });
    }

    private void started(Session session) {
        if (current != session) return;
        showStatus("player.playing");
        if (session.started) return; // resume does not create another history row
        session.started = true;
        session.lastSavedAt = System.nanoTime();
        worker.execute(() -> {
            try {
                session.historyId = service.start(session.userId, session.track);
                Platform.runLater(() -> { if (!closed) historyChanged.run(); });
            }
            catch (RuntimeException error) { reportHistoryError(session, error); }
        });
    }

    public void tick() {
        Session session = current;
        if (session != null && session.started && player.isPlaying()
                && System.nanoTime() - session.lastSavedAt >= 5_000_000_000L) {
            save(session, false, false);
        }
    }

    private void save(Session session, boolean completed, boolean force) {
        if (!session.started) return;
        double position = completed ? Math.max(player.getDurationSeconds(), player.getCurrentTimeSeconds())
                : player.getCurrentTimeSeconds();
        int seconds = (int) Math.floor(position);
        session.lastSavedAt = System.nanoTime();
        if (!force && seconds == session.lastSavedSeconds) return;
        session.lastSavedSeconds = seconds;
        worker.execute(() -> {
            if (session.historyId == null) return;
            try { service.saveProgress(session.userId, session.historyId, session.track, seconds, completed); }
            catch (RuntimeException error) { reportHistoryError(session, error); }
        });
    }

    private void reportHistoryError(Session session, RuntimeException error) {
        LOG.log(Level.WARNING, "Could not save listening history", error);
        Platform.runLater(() -> {
            if (!closed && current == session) showStatus("player.historyFailed");
        });
    }

    private void finish(boolean completed) {
        Session session = current;
        if (session != null) {
            save(session, completed, true);
            current = null;
        }
    }

    public void stop() {
        request++;
        loading = false;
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
    public boolean hasTrack() { return loading || player.hasTrack(); }

    @Override public void close() {
        if (closed) return;
        closed = true;
        stop();
        worker.shutdown(); // do not cancel the last history write
    }
}
