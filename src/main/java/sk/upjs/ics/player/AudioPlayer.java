package sk.upjs.ics.player;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

import java.net.URI;
import java.util.function.Consumer;
import java.util.logging.Logger;

/** Owns exactly one JavaFX MediaPlayer. All calls are on the FX thread. */
public final class AudioPlayer implements AutoCloseable {
    private static final Logger LOGGER = Logger.getLogger(AudioPlayer.class.getName());
    private MediaPlayer currentPlayer;
    private Consumer<MediaException> errorHandler;
    private double volume = 0.5;

    public void play(String audioUrl) {
        play(audioUrl, () -> {}, () -> {});
    }

    public void play(String audioUrl, Runnable onPlaying, Runnable onEnd) {
        requireFxThread();
        URI uri = URI.create(audioUrl == null ? "" : audioUrl.trim());
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http")
                || scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("file"))) {
            throw new IllegalArgumentException("Audio URL must use http, https or file.");
        }
        Media media = new Media(uri.toString());
        MediaPlayer next = new MediaPlayer(media);
        disposeCurrentPlayer();
        currentPlayer = next;
        next.setVolume(volume);
        next.setOnPlaying(() -> { if (currentPlayer == next) onPlaying.run(); });
        next.setOnEndOfMedia(() -> {
            if (currentPlayer != next) return;
            try { onEnd.run(); }
            finally { if (currentPlayer == next) disposeCurrentPlayer(); }
        });
        next.setOnError(() -> handleError(next, next.getError()));
        media.setOnError(() -> handleError(next, media.getError()));
        if (next.getError() != null) handleError(next, next.getError());
        else if (media.getError() != null) handleError(next, media.getError());
        else next.play();
    }

    public void pause() { requireFxThread(); if (currentPlayer != null) currentPlayer.pause(); }
    public void resume() { requireFxThread(); if (currentPlayer != null) currentPlayer.play(); }
    public void stop() { requireFxThread(); disposeCurrentPlayer(); }
    public Image embeddedCover() {
        requireFxThread();
        if (currentPlayer == null) return null;
        Object cover = currentPlayer.getMedia().getMetadata().get("image");
        return cover instanceof Image image ? image : null;
    }
    public boolean hasTrack() { requireFxThread(); return currentPlayer != null; }
    public MediaPlayer.Status getStatus() {
        requireFxThread();
        return currentPlayer == null ? MediaPlayer.Status.STOPPED : currentPlayer.getStatus();
    }
    public boolean isPlaying() { return getStatus() == MediaPlayer.Status.PLAYING; }
    public boolean isPaused() { return getStatus() == MediaPlayer.Status.PAUSED; }
    public void togglePlayPause() { if (isPlaying()) pause(); else resume(); }

    public void setVolume(double value) {
        requireFxThread();
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Invalid volume.");
        volume = Math.max(0, Math.min(1, value));
        if (currentPlayer != null) currentPlayer.setVolume(volume);
    }
    public double getVolume() { requireFxThread(); return volume; }
    public double getDurationSeconds() {
        requireFxThread();
        return currentPlayer == null ? 0 : seconds(currentPlayer.getTotalDuration());
    }
    public double getCurrentTimeSeconds() {
        requireFxThread();
        return currentPlayer == null ? 0 : seconds(currentPlayer.getCurrentTime());
    }
    public void seek(double value) {
        requireFxThread();
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Invalid position.");
        double duration = getDurationSeconds();
        if (currentPlayer != null && duration > 0) {
            currentPlayer.seek(Duration.seconds(Math.max(0, Math.min(duration, value))));
        }
    }
    private double seconds(Duration duration) {
        return duration == null || duration.isUnknown() || duration.isIndefinite()
                ? 0 : Math.max(0, duration.toSeconds());
    }
    public void setErrorHandler(Consumer<MediaException> handler) {
        requireFxThread(); errorHandler = handler;
    }
    private void handleError(MediaPlayer player, MediaException error) {
        if (currentPlayer != player) return;
        try {
            if (errorHandler != null) errorHandler.accept(error);
            else LOGGER.warning("Audio playback failed: " + error);
        } finally {
            if (currentPlayer == player) disposeCurrentPlayer();
        }
    }
    private void disposeCurrentPlayer() {
        MediaPlayer player = currentPlayer;
        currentPlayer = null;
        if (player != null) {
            player.stop();
            player.dispose();
        }
    }
    @Override public void close() { stop(); }
    private void requireFxThread() {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("Use the JavaFX thread.");
    }
}
