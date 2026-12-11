package sk.upjs.ics.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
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
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.util.Duration;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.User;
import sk.upjs.ics.player.PlaybackSession;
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
    @FXML private Button favoriteButton;
    @FXML private Button addToPlaylistButton;
    private boolean playlistAddBusy;
    private final sk.upjs.ics.player.PlaybackQueue queue = new sk.upjs.ics.player.PlaybackQueue();
    private final Button previous = new Button("⏮");
    private final Button next = new Button("⏭");
    private final Button mode = new Button();
    private final Button queueButton = new Button("☷");
    private Long favoriteSongId;
    private boolean favorite;
    private final Map<VBox, Task<?>> homeLoads = new HashMap<>();

    private User user;
    private SearchController searchController;
    private DiscoverController discoverController;
    private PlaybackSession playback;
    private Timeline timer;
    private final Button playPause = new Button("Play");
    private final Button stop = new Button("Stop");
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
        playback = new PlaybackSession(Factory.INSTANCE.getPlaybackService(), playerStatus::setText, () -> {
            loadRecent();
            loadRecommendations();
        });
        playback.setOnFinished(() -> playQueued(queue.next(true)));
        playerStatus.setText(sk.upjs.ics.ui.UiText.text("state.ready"));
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
        // Keep the logged-in user and volume. Replacing the scene ends the old playback session.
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
        stage.setScene(nextScene);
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
        Node oldBottom = root.getBottom();
        root.setBottom(null);
        Label volumeLabel = new Label(sk.upjs.ics.ui.UiText.text("player.volume"));
        stop.setText(sk.upjs.ics.ui.UiText.text("player.stop"));
        HBox controls = new HBox(8, previous, playPause, next, stop, mode, queueButton,
                position, time, volumeLabel, volume, playerStatus);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(0, 24, 12, 24));
        HBox.setHgrow(position, Priority.ALWAYS);
        position.setMaxWidth(Double.MAX_VALUE);
        position.getStyleClass().add("player-seek");
        volume.getStyleClass().add("player-volume");
        volume.setPrefWidth(100);
        String addLabel = LanguageManager.text("search.add");
        addToPlaylistButton.setTooltip(new Tooltip(addLabel));
        addToPlaylistButton.setAccessibleText(addLabel);
        for (Label label : new Label[]{time, playerStatus, volumeLabel}) {
            label.setStyle("-fx-text-fill: -music-muted;");
        }
        for (Button button : new Button[]{previous, playPause, next, stop, mode, queueButton}) {
            button.setStyle("-fx-background-color: -music-accent-soft; -fx-text-fill: -music-accent-text; -fx-cursor: hand;");
        }
        previous.setTooltip(new Tooltip(updateText("previous")));
        next.setTooltip(new Tooltip(updateText("next")));
        queueButton.setTooltip(new Tooltip(updateText("queue")));
        previous.setOnAction(e -> playQueued(queue.previous()));
        next.setOnAction(e -> playQueued(queue.next(false)));
        mode.setOnAction(e -> { queue.cycleMode(); updateQueueControls(); });
        queueButton.setOnAction(e -> showQueue());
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
        playPause.setText(sk.upjs.ics.ui.UiText.text(playback.isPlaying() ? "player.pause" : "player.play"));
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
        queueButton.setDisable(queue.tracks().isEmpty());
        mode.setText(switch (queue.mode()) {
            case OFF -> "↻";
            case ONE -> "↻1";
            case ALL -> "↻∞";
            case SHUFFLE -> "⤨";
        });
        String description = updateText("mode." + queue.mode().name().toLowerCase(Locale.ROOT));
        if (!description.equals(mode.getAccessibleText())) {
            mode.setTooltip(new Tooltip(description));
            mode.setAccessibleText(description);
        }
    }

    private void showQueue() {
        Dialog<SearchResult> dialog = new Dialog<>();
        dialog.initOwner(centerContent.getScene().getWindow());
        WindowFrame.style(dialog);
        dialog.setTitle(updateText("queue"));
        dialog.setHeaderText(updateText("queue"));
        ListView<SearchResult> list = new ListView<>();
        list.getItems().setAll(queue.tracks());
        list.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(SearchResult track, boolean empty) {
                super.updateItem(track, empty);
                setText(empty || track == null ? null : (getIndex() == queue.index() ? "▶ " : "")
                        + track.title() + " · " + track.artist());
            }
        });
        list.getSelectionModel().select(queue.index());
        dialog.getDialogPane().setContent(list);
        ButtonType play = new ButtonType(sk.upjs.ics.ui.UiText.text("player.play"), ButtonBar.ButtonData.OK_DONE);
        ButtonType close = new ButtonType(LanguageManager.text("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(play, close);
        dialog.setResultConverter(button -> button == play ? list.getSelectionModel().getSelectedItem() : null);
        dialog.showAndWait().ifPresent(track -> {
            int selected = queue.tracks().indexOf(track);
            if (selected >= 0) playQueued(queue.select(selected));
        });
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
        favoriteButton.setText(favorite ? "♥" : "♡");
        favoriteButton.setStyle("-fx-background-color: transparent; -fx-font-size: 30px; -fx-cursor: hand; -fx-text-fill: "
                + (favorite ? "#e34d76" : "-music-accent-text") + ";");
        favoriteButton.setTooltip(new Tooltip(updateText(favorite ? "favorite.remove" : "favorite.add")));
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
            collectionItems.getChildren().add(homeButton("♥ " + updateText("favorites"), () -> openPlaylists(null, true)));
            for (Playlist playlist : playlists) {
                collectionItems.getChildren().add(homeButton(playlist.getName(), () -> openPlaylists(playlist)));
            }
        });
        loadHome(discoverItems, () -> {
            List<Song> songs = Factory.INSTANCE.getDiscoverService().getDailySongs(userId, 5);
            if (!songs.isEmpty()) return describe(songs);
            List<Song> catalog = Factory.INSTANCE.getSongService().getPublicSongs();
            if (!catalog.isEmpty()) return describe(catalog.stream().limit(5).toList());
            try {
                return Factory.INSTANCE.getJamendoDAO().search("").stream()
                        .limit(5).map(SearchResult::remote).toList();
            } catch (IllegalStateException unavailable) {
                return List.<SearchResult>of();
            }
        }, tracks -> showTracks(discoverItems, tracks, "home.noDiscover"));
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
        return songs.stream().map(Factory.INSTANCE.getSearchService()::describe).toList();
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
            Stage stage = new Stage(StageStyle.UNDECORATED);
            stage.setTitle(LanguageManager.text("app.account.title"));
            stage.setScene(WindowFrame.scene(stage, view));
            stage.initOwner(userAvatarButton.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setResizable(false);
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
            Stage stage = new Stage(StageStyle.UNDECORATED);
            stage.setTitle(LanguageManager.text("app.playlists.title"));
            stage.setScene(WindowFrame.scene(stage, view));
            stage.initOwner(userAvatarButton.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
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
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
