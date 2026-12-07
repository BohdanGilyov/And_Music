package sk.upjs.ics.player;

import javafx.application.Platform;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;

import java.net.URI;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AudioPlayer implements AutoCloseable {

    private static final Logger LOGGER = Logger.getLogger(AudioPlayer.class.getName());

    private MediaPlayer currentPlayer;
    private Consumer<MediaException> errorHandler;

    /**
     * Replaces the current track and starts playing the supplied audio URL.
     * Must be called on the JavaFX Application Thread.
     */
    public void play(String audioUrl) {
        requireFxThread();
        URI uri = validateAudioUrl(audioUrl);

        Media media = new Media(uri.toString());
        MediaPlayer nextPlayer = new MediaPlayer(media);
        nextPlayer.setOnError(() -> handleError(nextPlayer, nextPlayer.getError()));
        media.setOnError(() -> handleError(nextPlayer, media.getError()));
        nextPlayer.setOnEndOfMedia(() -> disposeIfCurrent(nextPlayer));

        disposeCurrentPlayer();
        currentPlayer = nextPlayer;
        nextPlayer.play();
    }

    public void pause() {
        requireFxThread();
        if (currentPlayer != null) {
            currentPlayer.pause();
        }
    }

    public void resume() {
        requireFxThread();
        if (currentPlayer != null) {
            currentPlayer.play();
        }
    }

    /**
     * Stops playback and releases the current JavaFX media resources.
     */
    public void stop() {
        requireFxThread();
        disposeCurrentPlayer();
    }

    public boolean isPlaying() {
        requireFxThread();
        return currentPlayer != null
                && currentPlayer.getStatus() == MediaPlayer.Status.PLAYING;
    }

    /**
     * Installs a callback invoked on the JavaFX Application Thread when media fails.
     * If no callback is installed, failures are written to the application logger.
     */
    public void setErrorHandler(Consumer<MediaException> errorHandler) {
        requireFxThread();
        this.errorHandler = errorHandler;
    }

    @Override
    public void close() {
        stop();
    }

    private URI validateAudioUrl(String audioUrl) {
        if (audioUrl == null || audioUrl.isBlank()) {
            throw new IllegalArgumentException("Audio URL must not be empty.");
        }

        URI uri;
        try {
            uri = URI.create(audioUrl.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Audio URL is invalid.", e);
        }

        String scheme = uri.getScheme();
        if (!uri.isAbsolute() || scheme == null
                || !(scheme.equalsIgnoreCase("http")
                || scheme.equalsIgnoreCase("https")
                || scheme.equalsIgnoreCase("file"))) {
            throw new IllegalArgumentException(
                    "Audio URL must use the http, https, or file scheme.");
        }

        return uri;
    }

    private void handleError(MediaPlayer player, MediaException error) {
        if (currentPlayer != player) {
            return;
        }
        currentPlayer = null;
        player.dispose();

        if (error != null && errorHandler != null) {
            errorHandler.accept(error);
        } else if (error != null) {
            LOGGER.log(Level.WARNING, "Audio playback failed.", error);
        } else {
            LOGGER.warning("Audio playback failed with an unknown media error.");
        }
    }

    private void disposeIfCurrent(MediaPlayer player) {
        if (currentPlayer == player) {
            disposeCurrentPlayer();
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

    private void requireFxThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException(
                    "AudioPlayer must be used on the JavaFX Application Thread.");
        }
    }
}
