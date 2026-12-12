package sk.upjs.ics.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.value.ChangeListener;
import javafx.concurrent.Task;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.Song;
import java.nio.file.Path;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.util.Duration;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.User;
import sk.upjs.ics.player.PlaybackSession;
import sk.upjs.ics.player.PlaybackQueue;
import sk.upjs.ics.ui.Icons;
import sk.upjs.ics.ui.Icons.Symbol;
import sk.upjs.ics.ui.LanguageManager;
import sk.upjs.ics.ui.ThemeManager;
import sk.upjs.ics.ui.WindowFrame;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MainController {
    private static final Logger LOG = Logger.getLogger(MainController.class.getName());

    @FXML private Button themeButton;
    @FXML private Button homeButton;
    @FXML private Button discoverButton;
    @FXML private ComboBox<String> languageBox;
    @FXML private Text greetingLabel;
    @FXML private Label roleLabel;
    @FXML private Button userAvatarButton;
    @FXML private TextField searchField;
    @FXML private StackPane centerContent;
    @FXML private Node homeContent;
    @FXML private Label currentTrackTitleLabel;
    @FXML private Label currentTrackArtistLabel;

    @FXML private VBox collectionItems, recommendationItems, discoverItems, recentItems;
    @FXML private ImageView trackCover;
    @FXML private Label trackCoverPlaceholder;
    @FXML private Button favoriteButton;
    @FXML private Button addToPlaylistButton;
    private boolean playlistAddBusy;
    private PlaybackQueue queue = new PlaybackQueue();
    private final Button previous = new Button();
    private final Button next = new Button();
    private final Button mode = new Button();
    private final Button queueButton = new Button();
    private final VBox queuePanel = new VBox(12);
    private final ListView<SearchResult> queueList = new ListView<>();
    private final Button queuePlay = new Button();
    private TranslateTransition queueSlide;
    private boolean queueOpen;
    private int renderedQueueIndex = -2;
    private Long favoriteSongId;
    private boolean favorite;
    private final Map<VBox, Task<?>> homeLoads = new HashMap<>();

    private User user;
    private SearchController searchController;
    private DiscoverController discoverController;
    private PlaybackSession playback;
    private Timeline timer;
    private final Button playPause = new Button();
    private final Button stop = new Button();
    private final Slider position = new Slider(0, 1, 0);
    private final Slider volume = new Slider(0, 100, 50);
    private final Label time = new Label("0:00 / 0:00");
    private final Label playerStatus = new Label("Ready");
    private boolean showingTrack;
    private boolean updatingPosition;
    private boolean updatingLanguage;
    private boolean disposed;
    private Scene watchedScene;
    private Window watchedWindow;
    private final EventHandler<WindowEvent> hiddenHandler = event -> dispose();
    private final ChangeListener<Window> windowListener = (obs, oldWindow, window) -> {
        if (oldWindow != null && window != oldWindow) dispose();
        else if (window != null) watchWindow(window);
    };

    @FXML private void initialize() {
        ThemeManager.bindToggle(themeButton);
        initializeLanguageBox();
        playback = new PlaybackSession(Factory.INSTANCE.getPlaybackService(), playerStatus::setText);
        attachPlayer();
        installPlayerControls();
        timer = new Timeline(new KeyFrame(Duration.millis(250), event -> refreshPlayer()));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
        // On logout the old scene loses its window; on close the window is hidden.
        centerContent.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (oldScene != null && scene == null) dispose();
            if (scene != null) watchScene(scene);
        });
        if (centerContent.getScene() != null) watchScene(centerContent.getScene());
        refreshPlayer();
    }

    private void attachPlayer() {
        playback.attachView(playerStatus::setText, () -> {
            loadRecent();
            loadRecommendations();
        }, () -> playQueued(queue.next(true)));
    }

    private void takeOverPlayer(MainController previousView) {
        playback.close(); // the new controller has not started a track yet
        playback = previousView.playback;
        previousView.playback = null; // dispose() must not close the transferred player
        queue = previousView.queue;
        attachPlayer();
        showingTrack = previousView.showingTrack;
        if (showingTrack) {
            currentTrackTitleLabel.setText(previousView.currentTrackTitleLabel.getText());
            currentTrackArtistLabel.setText(previousView.currentTrackArtistLabel.getText());
            trackCover.setImage(previousView.trackCover.getImage());
        }
        if (previousView.queueOpen) setQueueOpen(true);
        refreshPlayer();
    }

    private void initializeLanguageBox() {
        updatingLanguage = true;
        try {
            languageBox.getItems().setAll(
                    LanguageManager.text("language.english"),
                    LanguageManager.text("language.slovak"),
                    LanguageManager.text("language.ukrainian"));
            languageBox.getSelectionModel().select(switch (LanguageManager.getLanguageCode()) {
                case "sk" -> 1;
                case "uk" -> 2;
                default -> 0;
            });
        } finally {
            updatingLanguage = false;
        }
    }

    @FXML private void handleLanguageChanged() {
        if (updatingLanguage || disposed || user == null || languageBox.getScene() == null) return;
        String nextLanguage = switch (languageBox.getSelectionModel().getSelectedIndex()) {
            case 0 -> "en";
            case 1 -> "sk";
            case 2 -> "uk";
            default -> null;
        };
        String previousLanguage = LanguageManager.getLanguageCode();
        if (nextLanguage == null || nextLanguage.equals(previousLanguage)) return;

        // FXML resolves %resource keys when loading, so rebuild the view for the new language.
        Stage stage = (Stage) languageBox.getScene().getWindow();
        MainController replacement = null;
        Scene nextScene;
        try {
            LanguageManager.setLanguage(nextLanguage);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Main.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent view = loader.load();
            replacement = loader.getController();
            replacement.setUser(user);
            replacement.volume.setValue(volume.getValue());
            nextScene = WindowFrame.scene(stage, view);
        } catch (IOException | RuntimeException e) {
            if (replacement != null) replacement.dispose();
            LOG.log(Level.WARNING, "Could not reload the main screen for the selected language", e);
            try {
                if (!previousLanguage.equals(LanguageManager.getLanguageCode())) {
                    LanguageManager.setLanguage(previousLanguage);
                }
            } catch (RuntimeException rollbackError) {
                LOG.log(Level.WARNING, "Could not restore the previous language", rollbackError);
            }
            initializeLanguageBox();
            showError(LanguageManager.text("language.label"), LanguageManager.text("language.saveFailed"));
            return;
        }
        replacement.takeOverPlayer(this);
        WindowFrame.replaceScene(stage, nextScene, stage.getTitle());
        dispose();
    }

    private void watchScene(Scene scene) {
        if (disposed || watchedScene == scene) return;
        if (watchedScene != null) watchedScene.windowProperty().removeListener(windowListener);
        watchedScene = scene;
        scene.windowProperty().addListener(windowListener);
        if (scene.getWindow() != null) watchWindow(scene.getWindow());
    }

    private void watchWindow(Window window) {
        if (watchedWindow == window) return;
        if (watchedWindow != null) watchedWindow.removeEventHandler(WindowEvent.WINDOW_HIDDEN, hiddenHandler);
        watchedWindow = window;
        watchedWindow.addEventHandler(WindowEvent.WINDOW_HIDDEN, hiddenHandler);
    }

    private void installPlayerControls() {
        // Preserve the existing Main.fxml and its title/artist labels and theme.
        BorderPane root = (BorderPane) centerContent.getParent();
        installQueuePanel(root);
        Node oldBottom = root.getBottom();
        root.setBottom(null);
        Label volumeLabel = new Label(sk.upjs.ics.ui.UiText.text("player.volume"));
        HBox controls = new HBox(8, previous, playPause, next, stop, mode, queueButton,
                position, time, volumeLabel, volume, playerStatus);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(0, 24, 12, 24));
        HBox.setHgrow(position, Priority.ALWAYS);
        position.setMinWidth(40);
        position.setMaxWidth(Double.MAX_VALUE);
        position.getStyleClass().add("player-seek");
        volume.getStyleClass().add("player-volume");
        volume.setMinWidth(55);
        volume.setPrefWidth(100);
        Icons.set(addToPlaylistButton, Symbol.ADD);
        Icons.describe(addToPlaylistButton, LanguageManager.text("search.add"));
        trackCoverPlaceholder.setText(null);
        trackCoverPlaceholder.setGraphic(Icons.create(Symbol.MUSIC));
        for (Label label : new Label[]{time, playerStatus, volumeLabel}) {
            label.setStyle("-fx-text-fill: -music-muted;");
        }
        for (Button button : new Button[]{previous, playPause, next, stop, mode, queueButton}) {
            button.getStyleClass().add("player-icon-button");
        }
        Icons.set(previous, Symbol.PREVIOUS);
        Icons.set(next, Symbol.NEXT);
        Icons.set(playPause, Symbol.PLAY);
        Icons.set(stop, Symbol.STOP);
        Icons.set(queueButton, Symbol.QUEUE);
        Icons.describe(previous, updateText("previous"));
        Icons.describe(next, updateText("next"));
        Icons.describe(stop, sk.upjs.ics.ui.UiText.text("player.stop"));
        Icons.describe(queueButton, updateText("queue"));
        previous.setOnAction(e -> playQueued(queue.previous()));
        next.setOnAction(e -> playQueued(queue.next(false)));
        mode.setOnAction(e -> { queue.cycleMode(); updateQueueControls(); });
        queueButton.setOnAction(e -> setQueueOpen(!queueOpen));
        updateQueueControls();
        renderFavorite();
        VBox bottom = new VBox(oldBottom, controls);
        bottom.setStyle("-fx-background-color: -music-surface;");
        root.setBottom(bottom);
        playPause.setOnAction(event -> { playback.togglePlayPause(); refreshPlayer(); });
        stop.setOnAction(event -> { playback.stop(); refreshPlayer(); });
        volume.valueProperty().addListener((obs, oldValue, value) -> playback.setVolume(value.doubleValue() / 100));
        position.valueChangingProperty().addListener((obs, wasChanging, changing) -> {
            if (!changing && !updatingPosition) playback.seek(position.getValue());
        });
        // Mouse clicks and keyboard steps also seek; dragging seeks once on release.
        position.valueProperty().addListener((obs, oldValue, value) -> {
            if (!updatingPosition && !position.isValueChanging()) playback.seek(value.doubleValue());
        });
    }

    private void refreshPlayer() {
        if (disposed) return;
        playback.tick();
        double duration = playback.duration();
        double elapsed = playback.position();
        updatingPosition = true;
        try {
            position.setMax(Math.max(1, duration));
            if (!position.isValueChanging()) position.setValue(elapsed);
        } finally { updatingPosition = false; }
        position.setDisable(duration <= 0);
        time.setText(formatTime(position.isValueChanging() ? position.getValue() : elapsed)
                + " / " + formatTime(duration));
        Icons.set(playPause, playback.isPlaying() ? Symbol.PAUSE : Symbol.PLAY);
        Icons.describe(playPause, sk.upjs.ics.ui.UiText.text(playback.isPlaying() ? "player.pause" : "player.play"));
        playPause.setDisable(!playback.canPause());
        boolean active = playback.hasTrack();
        stop.setDisable(!active);
        updateQueueControls();
        refreshFavorite();
        updateAddToPlaylistButton();
        if (!active && showingTrack) {
            trackCover.setImage(null);
            currentTrackTitleLabel.setText(LanguageManager.text("player.empty"));
            currentTrackArtistLabel.setText(LanguageManager.text("player.choose"));
            showingTrack = false;
        } else if (active && (trackCover.getImage() == null || trackCover.getImage().isError())) {
            Image embedded = playback.embeddedCover();
            if (embedded != null) trackCover.setImage(embedded);
        }
    }

    private String formatTime(double seconds) {
        int value = (int) Math.max(0, seconds);
        return String.format("%d:%02d", value / 60, value % 60);
    }

    private void playTrack(SearchResult result) {
        if (result == null || !result.playable()) return;
        queue.start(result, List.of(result), false);
        playQueued(result);
    }

    private void playPlaylistTrack(SearchResult result, List<SearchResult> tracks) {
        if (result == null || !result.playable()) return;
        queue.start(result, tracks, true);
        playQueued(result);
    }

    private static String updateText(String key) {
        return sk.upjs.ics.ui.MusicUpdateText.text(key);
    }

    private void updateQueueControls() {
        previous.setDisable(!queue.hasPrevious());
        next.setDisable(!queue.hasNext());
        Icons.set(mode, switch (queue.mode()) {
            case OFF, ALL -> Symbol.REPEAT;
            case ONE -> Symbol.REPEAT_ONE;
            case SHUFFLE -> Symbol.SHUFFLE;
        });
        mode.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("active"),
                queue.mode() != sk.upjs.ics.player.PlaybackQueue.Mode.OFF);
        Icons.describe(mode, updateText("mode." + queue.mode().name().toLowerCase(Locale.ROOT)));
        if (queueOpen) refreshQueuePanel();
    }

    private void installQueuePanel(BorderPane root) {
        Label heading = new Label(updateText("queue"));
        heading.getStyleClass().add("queue-heading");
        heading.setWrapText(true);
        heading.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(heading, Priority.ALWAYS);
        Button close = new Button();
        Icons.set(close, Symbol.CLOSE);
        Icons.describe(close, updateText("queue.close"));
        close.getStyleClass().add("player-icon-button");
        close.setOnAction(e -> setQueueOpen(false));
        HBox header = new HBox(8, heading, close);
        header.setAlignment(Pos.CENTER_LEFT);

        Label empty = new Label(updateText("queue.empty"));
        empty.setWrapText(true);
        queueList.setPlaceholder(empty);
        queueList.setMinHeight(0);
        queueList.setFixedCellSize(52);
        VBox.setVgrow(queueList, Priority.ALWAYS);
        queueList.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(SearchResult track, boolean emptyCell) {
                super.updateItem(track, emptyCell);
                setText(null);
                setGraphic(null);
                setAccessibleText(null);
                if (emptyCell || track == null) return;
                boolean current = getIndex() == queue.index();
                Label title = new Label(Objects.toString(track.title(), ""));
                title.getStyleClass().add("queue-track-title");
                Label artist = new Label(Objects.toString(track.artist(), ""));
                artist.getStyleClass().add("queue-track-artist");
                title.setMaxWidth(Double.MAX_VALUE);
                artist.setMaxWidth(Double.MAX_VALUE);
                VBox info = new VBox(2, title, artist);
                info.setMinWidth(0);
                HBox.setHgrow(info, Priority.ALWAYS);
                HBox row = new HBox(8, Icons.create(current ? Symbol.PLAY : Symbol.MUSIC), info);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setMaxWidth(Double.MAX_VALUE);
                row.getStyleClass().add("queue-track");
                if (current) row.getStyleClass().add("queue-current");
                setGraphic(row);
                setAccessibleText((current ? updateText("queue.current") + ": " : "")
                        + track.title() + " - " + track.artist());
            }
        });
        queueList.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && e.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                // Ignore double-clicks on empty list space or the scrollbar.
                Node node = e.getPickResult().getIntersectedNode();
                while (node != null && !(node instanceof ListCell<?>)) node = node.getParent();
                if (node instanceof ListCell<?> cell && !cell.isEmpty()) playQueueSelection();
            }
        });
        queueList.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) { playQueueSelection(); e.consume(); }
        });
        queuePlay.setText(sk.upjs.ics.ui.UiText.text("player.play"));
        queuePlay.setGraphic(Icons.create(Symbol.PLAY));
        queuePlay.getStyleClass().add("queue-play");
        queuePlay.setMaxWidth(Double.MAX_VALUE);
        queuePlay.disableProperty().bind(queueList.getSelectionModel().selectedItemProperty().isNull());
        queuePlay.setOnAction(e -> playQueueSelection());
        queuePanel.getStyleClass().add("queue-panel");
        queuePanel.getChildren().setAll(header, queueList, queuePlay);
        queuePanel.setPrefWidth(310);
        queuePanel.setMaxWidth(310);
        queuePanel.setMinWidth(0);
        queuePanel.setVisible(false);
        queuePanel.setManaged(false);

        // The overlay is a sibling of centerContent: navigation can replace its
        // contents without removing the queue or blocking the rest of the window.
        root.setCenter(null);
        StackPane shell = new StackPane(centerContent, queuePanel);
        shell.setMinSize(0, 0);
        StackPane.setAlignment(queuePanel, Pos.CENTER_RIGHT);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(shell.widthProperty());
        clip.heightProperty().bind(shell.heightProperty());
        shell.setClip(clip);
        root.setCenter(shell);
        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (queueOpen && e.getCode() == KeyCode.ESCAPE) {
                setQueueOpen(false);
                e.consume();
            }
        });
    }

    private void setQueueOpen(boolean open) {
        if (queueOpen == open) return;
        queueOpen = open;
        if (queueSlide != null) queueSlide.stop();
        if (open) {
            refreshQueuePanel();
            if (!queuePanel.isVisible()) {
                queuePanel.setTranslateX(queuePanel.getPrefWidth());
                queuePanel.setManaged(true);
                queuePanel.setVisible(true);
            }
        } else {
            queueButton.requestFocus();
        }
        Icons.describe(queueButton, updateText(open ? "queue.close" : "queue"));
        queueButton.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("active"), open);
        queueSlide = new TranslateTransition(Duration.millis(180), queuePanel);
        queueSlide.setToX(open ? 0 : queuePanel.getPrefWidth());
        queueSlide.setOnFinished(e -> {
            if (!queueOpen) {
                queuePanel.setVisible(false);
                queuePanel.setManaged(false);
            }
        });
        queueSlide.play();
    }

    private void refreshQueuePanel() {
        List<SearchResult> tracks = queue.tracks();
        boolean changed = !queueList.getItems().equals(tracks);
        int index = queue.index();
        if (changed) queueList.getItems().setAll(tracks);
        if (changed || renderedQueueIndex != index) {
            renderedQueueIndex = index;
            queueList.refresh();
            if (index >= 0 && index < tracks.size()) {
                queueList.getSelectionModel().select(index);
                queueList.scrollTo(index);
            } else queueList.getSelectionModel().clearSelection();
        }
    }

    private void playQueueSelection() {
        SearchResult selected = queueList.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        int index = queue.tracks().indexOf(selected);
        if (index >= 0) playQueued(queue.select(index));
    }

    private void refreshFavorite() {
        Long id = playback.songId();
        favoriteButton.setDisable(id == null || user == null || user.getId() == null);
        if (id == null) {
            if (favorite) { favorite = false; renderFavorite(); }
            favoriteSongId = null;
            return;
        }
        if (Objects.equals(id, favoriteSongId)) return;
        favoriteSongId = id;
        favorite = false;
        if (id != null && user != null && user.getId() != null) {
            try {
                favorite = Factory.INSTANCE.getFavoriteSongService().isFavorite(user.getId(), id);
            } catch (RuntimeException error) {
                LOG.log(Level.WARNING, "Could not load favorite", error);
                favoriteButton.setDisable(true);
            }
        }
        renderFavorite();
    }

    private void renderFavorite() {
        Icons.set(favoriteButton, favorite ? Symbol.HEART_FILLED : Symbol.HEART);
        favoriteButton.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 7 12;");
        Icons.describe(favoriteButton, updateText(favorite ? "favorite.remove" : "favorite.add"));
    }

    @FXML private void toggleFavorite() {
        Long id = playback.songId();
        if (id == null || user == null) return;
        try {
            var service = Factory.INSTANCE.getFavoriteSongService();
            if (service.isFavorite(user.getId(), id)) service.removeFavorite(user.getId(), id);
            else service.addFavorite(user.getId(), id);
            favorite = service.isFavorite(user.getId(), id);
            favoriteSongId = id;
            renderFavorite();
            loadRecommendations();
        } catch (RuntimeException error) {
            LOG.log(Level.WARNING, "Favorite operation failed", error);
            showError(updateText("favorites"), sk.upjs.ics.ui.UiText.error(error));
        }
    }

    private void updateAddToPlaylistButton() {
        addToPlaylistButton.setDisable(playlistAddBusy || user == null || user.getId() == null
                || playback.songId() == null);
    }

    @FXML private void handleAddToPlaylist() {
        if (disposed || playlistAddBusy || user == null || user.getId() == null) return;
        // Capture the resolved PostgreSQL ID, not the Jamendo ID. The queue may advance
        // while the chooser is open, but the operation must still add this exact song.
        Long songId = playback.songId();
        if (songId == null) return;
        long userId = user.getId();
        String title = currentTrackTitleLabel.getText();
        runPlaylistTask(() -> Factory.INSTANCE.getPlaylistService().getUserPlaylists(userId), playlists -> {
            if (playlists.isEmpty()) {
                Alert notice = new Alert(Alert.AlertType.INFORMATION);
                WindowFrame.style(notice);
                LanguageManager.localizeAlertButtons(notice);
                notice.initOwner(centerContent.getScene().getWindow());
                notice.setTitle(LanguageManager.text("search.add"));
                notice.setHeaderText(null);
                notice.setContentText(updateText("playlist.createFirst"));
                notice.showAndWait();
                return;
            }
            Dialog<Playlist> dialog = new Dialog<>();
            dialog.initOwner(centerContent.getScene().getWindow());
            WindowFrame.style(dialog);
            dialog.setTitle(LanguageManager.text("search.add"));
            dialog.setHeaderText(updateText("playlist.choose") + ": " + title);
            ListView<Playlist> list = new ListView<>();
            list.getItems().setAll(playlists);
            list.setPrefHeight(Math.min(320, Math.max(100, playlists.size() * 42.0)));
            list.setCellFactory(view -> new ListCell<>() {
                @Override protected void updateItem(Playlist item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getName()
                            + (item.isPublic() ? " | " + LanguageManager.text("search.public") : ""));
                }
            });
            list.getSelectionModel().selectFirst();
            dialog.getDialogPane().setContent(list);
            ButtonType add = new ButtonType(LanguageManager.text("search.add"), ButtonBar.ButtonData.OK_DONE);
            ButtonType cancel = new ButtonType(LanguageManager.text("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().setAll(add, cancel);
            dialog.getDialogPane().lookupButton(add).disableProperty()
                    .bind(list.getSelectionModel().selectedItemProperty().isNull());
            dialog.setResultConverter(button -> button == add ? list.getSelectionModel().getSelectedItem() : null);
            dialog.showAndWait().ifPresent(playlist -> {
                if (disposed) return;
                playerStatus.setText(sk.upjs.ics.ui.UiText.text("search.adding"));
                runPlaylistTask(() -> {
                    Factory.INSTANCE.getPlaylistService().addSong(userId, playlist.getId(), songId);
                    return playlist.getName();
                }, name -> playerStatus.setText(sk.upjs.ics.ui.UiText.text("search.addedTo", name)));
            });
        });
    }

    private <T> void runPlaylistTask(Callable<T> action, Consumer<T> success) {
        playlistAddBusy = true;
        updateAddToPlaylistButton();
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return action.call(); }
        };
        task.setOnSucceeded(event -> {
            playlistAddBusy = false;
            if (disposed) return;
            updateAddToPlaylistButton();
            success.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            playlistAddBusy = false;
            if (disposed) return;
            updateAddToPlaylistButton();
            LOG.log(Level.WARNING, "Could not add current track to playlist", task.getException());
            showError(LanguageManager.text("search.add"), sk.upjs.ics.ui.UiText.error(task.getException()));
        });
        Thread thread = new Thread(task, "player-playlist");
        thread.setDaemon(true);
        thread.start();
    }

    private void playQueued(SearchResult result) {
        if (result == null || disposed || user == null || user.getId() == null) return;
        showingTrack = true;
        currentTrackTitleLabel.setText(result.title());
        currentTrackArtistLabel.setText(result.artist());
        showCover(result.coverUrl());
        playback.play(user.getId(), result);
        refreshPlayer();
    }

    private void showCover(String source) {
        trackCover.setImage(null);
        if (source == null || source.isBlank()) return;
        try {
            String url = source.trim();
            if (!url.matches("(?i)^(https?|file):.*")) url = Path.of(url).toUri().toString();
            trackCover.setImage(new Image(url, 108, 108, true, true, true));
        } catch (IllegalArgumentException ex) {
            LOG.log(Level.FINE, "Invalid cover image", ex);
        }
    }

    private void refreshHome() {
        if (disposed || user == null || user.getId() == null) return;
        long userId = user.getId();
        loadRecommendations();
        loadHome(collectionItems, () -> Factory.INSTANCE.getPlaylistService().getUserPlaylists(userId), playlists -> {
            collectionItems.getChildren().clear();
            Button favorites = homeButton(updateText("favorites"), () -> openPlaylists(null, true));
            favorites.setGraphic(Icons.create(Symbol.HEART));
            collectionItems.getChildren().add(favorites);
            for (Playlist playlist : playlists) {
                collectionItems.getChildren().add(homeButton(playlist.getName(), () -> openPlaylists(playlist)));
            }
        });
        loadHome(discoverItems, () -> Factory.INSTANCE.getDiscoverService().getDailySelection(userId, 5, false),
                selection -> {
                    showTracks(discoverItems, selection.tracks(), "home.noDiscover");
                    if (selection.offline()) {
                        var bundle = LanguageManager.bundle("sk.upjs.ics.discover");
                        boolean empty = selection.tracks().isEmpty();
                        Label notice = new Label(bundle.getString(empty ? "offlineEmpty" : "offline"));
                        notice.setWrapText(true);
                        if (empty) discoverItems.getChildren().clear();
                        discoverItems.getChildren().add(notice);
                    }
                });
        loadRecent();
    }

    private void loadRecommendations() {
        if (disposed || user == null || user.getId() == null) return;
        long userId = user.getId();
        loadHome(recommendationItems, () -> describe(
                Factory.INSTANCE.getRecommendationService().getRecommendations(userId, 5)),
                tracks -> showTracks(recommendationItems, tracks, "home.noRecommendations"));
    }

    private void loadRecent() {
        if (disposed || user == null || user.getId() == null) return;
        long userId = user.getId();
        loadHome(recentItems, () -> describe(Factory.INSTANCE.getPlaybackHistoryService().recentSongs(userId, 5)),
                tracks -> showTracks(recentItems, tracks, "home.noHistory"));
    }

    private List<SearchResult> describe(List<Song> songs) {
        return Factory.INSTANCE.getSearchService().describeAll(songs);
    }

    private <T> void loadHome(VBox section, Callable<T> query, Consumer<T> render) {
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return query.call(); }
        };
        Task<?> previous = homeLoads.put(section, task);
        if (previous != null) previous.cancel();
        if (section.getChildren().isEmpty()) homeMessage(section, "home.loading");
        task.setOnSucceeded(e -> {
            if (homeLoads.remove(section, task)) render.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            if (!homeLoads.remove(section, task)) return;
            LOG.log(Level.WARNING, "Could not load home section", task.getException());
            homeMessage(section, "home.failed");
        });
        Thread thread = new Thread(task, "home-content");
        thread.setDaemon(true);
        thread.start();
    }

    private void homeMessage(VBox box, String key) {
        Label message = new Label(LanguageManager.text(key));
        message.setWrapText(true);
        box.getChildren().setAll(message);
    }

    private Button homeButton(String title, Runnable action) {
        Button button = new Button(title);
        button.getStyleClass().add("home-entry");
        button.setMinWidth(0);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setTooltip(new Tooltip(title));
        button.setOnAction(e -> action.run());
        return button;
    }

    private Button trackButton(SearchResult track) {
        Button button = homeButton(track.title() + " · " + track.artist(), () -> playTrack(track));
        button.setDisable(!track.playable());
        return button;
    }

    private void showTracks(VBox box, List<SearchResult> tracks, String emptyKey) {
        box.getChildren().clear();
        for (SearchResult track : tracks) box.getChildren().add(trackButton(track));
        if (tracks.isEmpty()) homeMessage(box, emptyKey);
    }

    public void dispose() {
        if (disposed) return;
        disposed = true;
        if (watchedScene != null) watchedScene.windowProperty().removeListener(windowListener);
        if (watchedWindow != null) watchedWindow.removeEventHandler(WindowEvent.WINDOW_HIDDEN, hiddenHandler);
        homeLoads.values().forEach(task -> task.cancel());
        homeLoads.clear();
        if (timer != null) timer.stop();
        if (queueSlide != null) queueSlide.stop();
        disposeCenterControllers();
        if (playback != null) playback.close();
    }

    @FXML private void handleToggleTheme() { ThemeManager.toggle(); }
    public void setUser(User user) {
        this.user = Objects.requireNonNull(user, "user");
        String username = user.getUsername();
        greetingLabel.setText(LanguageManager.text("main.greeting",
                username == null || username.isBlank() ? LanguageManager.text("main.listener") : username));
        roleLabel.setText(LanguageManager.text(user.getRole() == null ? "role.unknown" :
                "role." + user.getRole().name().toLowerCase(Locale.ROOT)));
        userAvatarButton.setText(getAvatarInitials(username));
        refreshHome();
    }
    public User getUser() { return user; }
    private String getAvatarInitials(String username) {
        if (username == null || username.isBlank()) return "U";
        String[] parts = username.trim().split("\\s+");
        return (parts.length > 1 ? parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)
                : parts[0].substring(0, 1)).toUpperCase();
    }

    @FXML private void handleOpenUserInfo() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Userinfo.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent view = loader.load();
            UserInfoController controller = loader.getController();
            controller.setUser(user);
            controller.setOnUserChanged(updated -> setUser(updated));
            Stage stage = new Stage(WindowFrame.stageStyle());
            stage.setTitle(LanguageManager.text("app.account.title"));
            stage.initOwner(userAvatarButton.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setResizable(WindowFrame.usesNativeFrames());
            stage.setScene(WindowFrame.formScene(stage, view));
            stage.setOnHidden(event -> refreshHome());
            stage.show();
        } catch (IOException | RuntimeException e) { showError(LanguageManager.text("account.windowFailed"), sk.upjs.ics.ui.UiText.error(e)); }
    }

    @FXML private void handleOpenPlaylists() { openPlaylists(null); }

    private void openPlaylists(Playlist selected) { openPlaylists(selected, false); }

    private void openPlaylists(Playlist selected, boolean favorites) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Playlist.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent view = loader.load();
            PlaylistController controller = loader.getController();
            controller.setOnPlay(this::playPlaylistTrack);
            controller.setUser(user);
            if (favorites) controller.showFavorites();
            else if (selected != null) controller.selectPlaylist(selected);
            Stage stage = new Stage(WindowFrame.stageStyle());
            stage.setTitle(LanguageManager.text("app.playlists.title"));
            stage.initOwner(userAvatarButton.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setScene(WindowFrame.scene(stage, view));
            stage.setOnHidden(event -> {
                favoriteSongId = null;
                refreshFavorite();
                refreshHome();
            });
            stage.show();
        } catch (IOException | RuntimeException e) { showError(LanguageManager.text("main.playlistsUnavailable"), sk.upjs.ics.ui.UiText.error(e)); }
    }

    private void showEasterEgg() {
        var resource = getClass().getResource("/sk/upjs/ics/easterEgg.jpg");
        if (resource == null) {
            LOG.warning("Easter egg image is missing");
            return;
        }
        Image image = new Image(resource.toExternalForm());
        if (image.isError()) {
            LOG.log(Level.WARNING, "Could not load easter egg image", image.getException());
            return;
        }
        ImageView imageView = new ImageView(image);
        imageView.setPreserveRatio(true);
        imageView.setFitWidth(600);
        imageView.setFitHeight(400);
        StackPane content = new StackPane(imageView);
        Stage stage = new Stage();
        stage.initOwner(searchField.getScene().getWindow());
        stage.setTitle(LanguageManager.text("search.easterEgg"));
        stage.setScene(new Scene(content));
        stage.setResizable(false);
        stage.sizeToScene();
        stage.show();
    }

    @FXML private void handleSearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        if ("meow".equalsIgnoreCase(query)) {
            showEasterEgg();
            return;
        }
        if (searchController != null) { searchController.search(query); return; }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Search.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent view = loader.load();
            SearchController controller = loader.getController();
            controller.setOnPlay(this::playTrack);
            controller.setOnPlaylistPlay(this::playPlaylistTrack);
            controller.setUser(user);
            disposeCenterControllers();
            searchController = controller;
            centerContent.getChildren().setAll(view);
            updateNavigation(false, false);
            controller.search(query);
        } catch (IOException | RuntimeException e) { showError(LanguageManager.text("main.searchUnavailable"), sk.upjs.ics.ui.UiText.error(e)); }
    }

    @FXML private void handleDiscover() {
        if (disposed || discoverController != null) return;
        ResourceBundle bundle = LanguageManager.bundle("sk.upjs.ics.discover");
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Discover.fxml"));
            loader.setResources(bundle);
            Parent view = loader.load();
            DiscoverController controller = loader.getController();
            controller.setUser(user);
            controller.setOnPlay(this::playTrack);
            disposeCenterControllers();
            discoverController = controller;
            searchField.clear();
            centerContent.getChildren().setAll(view);
            updateNavigation(false, true);
            controller.load();
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Could not open Discover Daily", e);
            showError(bundle.getString("title"), bundle.getString("error"));
        }
    }

    @FXML private void handleHome() { searchField.clear(); showHomeContent(); }
    private void showHomeContent() {
        disposeCenterControllers();
        if (!centerContent.getChildren().contains(homeContent)) {
            centerContent.getChildren().setAll(homeContent);
        }
        updateNavigation(true, false);
        refreshHome();
    }

    private void disposeCenterControllers() {
        if (searchController != null) searchController.dispose();
        searchController = null;
        if (discoverController != null) discoverController.dispose();
        discoverController = null;
    }

    private void updateNavigation(boolean homeSelected, boolean discoverSelected) {
        styleNavigationButton(homeButton, homeSelected);
        styleNavigationButton(discoverButton, discoverSelected);
    }

    private void styleNavigationButton(Button button, boolean selected) {
        button.setStyle("-fx-background-color: " + (selected ? "-music-accent-soft" : "transparent")
                + "; -fx-background-radius: 8; -fx-text-fill: "
                + (selected ? "-music-accent-text" : "-music-secondary")
                + "; -fx-font-size: 14px; -fx-padding: 10 12; -fx-cursor: hand;");
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        WindowFrame.style(alert);
        LanguageManager.localizeAlertButtons(alert);
        if (centerContent.getScene() != null) alert.initOwner(centerContent.getScene().getWindow());
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
