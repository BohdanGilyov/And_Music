package sk.upjs.ics.controller;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.DiscoverService.Selection;

import java.text.MessageFormat;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DiscoverController {
    private static final Logger LOG = Logger.getLogger(DiscoverController.class.getName());
    private static final int DAILY_LIMIT = 20;

    @FXML private ResourceBundle resources;
    @FXML private Label statusLabel;
    @FXML private VBox tracksContainer;
    @FXML private Button refreshButton;

    private User user;
    private Consumer<SearchResult> onPlay = track -> {};
    private Task<Selection> activeLoad;
    private boolean disposed;

    public void setUser(User user) { this.user = user; }
    public void setOnPlay(Consumer<SearchResult> onPlay) {
        this.onPlay = Objects.requireNonNull(onPlay);
    }

    public void load() { load(false); }

    @FXML private void refresh() { load(true); }

    private void load(boolean refresh) {
        if (disposed) return;
        cancelLoad();
        tracksContainer.getChildren().clear();
        if (user == null || user.getId() == null) {
            statusLabel.setText(text("signIn"));
            refreshButton.setDisable(false);
            return;
        }
        long userId = user.getId();
        statusLabel.setText(text("loading"));
        refreshButton.setDisable(true);
        Task<Selection> task = new Task<>() {
            @Override protected Selection call() throws Exception {
                return Factory.INSTANCE.getDiscoverService().getDailySelection(userId, DAILY_LIMIT, refresh);
            }
        };
        activeLoad = task;
        task.setOnSucceeded(event -> {
            if (disposed || activeLoad != task) return;
            activeLoad = null;
            refreshButton.setDisable(false);
            Selection selection = task.getValue();
            List<SearchResult> tracks = selection.tracks();
            if (selection.offline()) statusLabel.setText(text(tracks.isEmpty() ? "offlineEmpty" : "offline"));
            else statusLabel.setText(tracks.isEmpty() ? text("empty") : text("count", tracks.size()));
            for (SearchResult track : tracks) tracksContainer.getChildren().add(createTrackRow(track));
        });
        task.setOnFailed(event -> {
            if (disposed || activeLoad != task) return;
            activeLoad = null;
            refreshButton.setDisable(false);
            LOG.log(Level.WARNING, "Could not load Discover Daily", task.getException());
            statusLabel.setText(text("error"));
        });
        Thread thread = new Thread(task, "discover-daily");
        thread.setDaemon(true);
        thread.start();
    }

    private HBox createTrackRow(SearchResult track) {
        Label title = new Label(display(track.title(), text("untitled")));
        title.setStyle("-fx-text-fill: -music-text; -fx-font-size: 15px; -fx-font-weight: bold;");
        title.setWrapText(true);
        String detail = display(track.artist(), text("unknownArtist"));
        if (track.album() != null && !track.album().isBlank()) detail += " | " + track.album();
        detail += " | " + (track.jamendoId() != null ? "Jamendo" : text("local"));
        Label artist = new Label(detail);
        artist.setStyle("-fx-text-fill: -music-muted; -fx-font-size: 12px;");
        artist.setWrapText(true);
        VBox info = new VBox(4, title, artist);
        info.setMinWidth(0);
        info.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(info, Priority.ALWAYS);

        Integer seconds = track.durationSeconds();
        Label duration = new Label(seconds == null ? "—" :
                String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
        duration.setStyle("-fx-text-fill: -music-secondary;");
        Button play = new Button(text("play"));
        play.setStyle("-fx-background-color: -music-accent; -fx-text-fill: -music-on-accent; "
                + "-fx-background-radius: 16; -fx-cursor: hand; -fx-padding: 7 16;");
        play.setDisable(!track.playable());
        play.setOnAction(event -> { if (!disposed) onPlay.accept(track); });
        HBox row = new HBox(12, cover(track), info, duration, play);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle("-fx-background-color: -music-surface; -fx-background-radius: 10; "
                + "-fx-border-color: -music-border; -fx-border-radius: 10;");
        return row;
    }

    private StackPane cover(SearchResult track) {
        StackPane frame = new StackPane(sk.upjs.ics.ui.Icons.create(sk.upjs.ics.ui.Icons.Symbol.MUSIC));
        frame.setMinSize(48, 48);
        frame.setPrefSize(48, 48);
        frame.setMaxSize(48, 48);
        frame.setStyle("-fx-background-color: -music-accent-soft; -fx-background-radius: 6;");
        if (track.coverUrl() != null && !track.coverUrl().isBlank()) {
            try {
                String source = track.coverUrl().trim();
                if (!source.matches("(?i)^(https?|file):.*")) source = Path.of(source).toUri().toString();
                Image image = new Image(source, 48, 48, true, true, true);
                ImageView view = new ImageView(image);
                view.setFitWidth(48);
                view.setFitHeight(48);
                view.setPreserveRatio(true);
                frame.getChildren().add(view);
            } catch (IllegalArgumentException ex) {
                LOG.log(Level.FINE, "Invalid Discover cover", ex);
            }
        }
        return frame;
    }

    private String text(String key, Object... args) {
        String value = resources.getString(key);
        return args.length == 0 ? value : new MessageFormat(value, resources.getLocale()).format(args);
    }

    private String display(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private void cancelLoad() {
        if (activeLoad != null) activeLoad.cancel();
        activeLoad = null;
    }

    public void dispose() {
        disposed = true;
        cancelLoad();
        onPlay = track -> {};
    }
}
