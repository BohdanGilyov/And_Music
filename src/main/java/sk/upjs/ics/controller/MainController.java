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

    @FXML private VBox collectionItems, libraryItems, discoverItems, recentItems;
    @FXML private ImageView trackCover;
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
        playback = new PlaybackSession(Factory.INSTANCE.getPlaybackService(), playerStatus::setText, this::loadRecent);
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
        Label volumeLabel = new Label("Volume");
        HBox controls = new HBox(12, playPause, stop, position, time,
                volumeLabel, volume, playerStatus);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(0, 24, 12, 24));
        HBox.setHgrow(position, Priority.ALWAYS);
        position.setMaxWidth(Double.MAX_VALUE);
        volume.setPrefWidth(100);
        for (Label label : new Label[]{time, playerStatus, volumeLabel}) {
            label.setStyle("-fx-text-fill: -music-muted;");
        }
        for (Button button : new Button[]{playPause, stop}) {
            button.setStyle("-fx-background-color: -music-accent-soft; -fx-text-fill: -music-accent-text; -fx-cursor: hand;");
        }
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
        playPause.setText(playback.isPlaying() ? "Pause" : "Play");
        playPause.setDisable(!playback.canPause());
        boolean active = playback.hasTrack();
        stop.setDisable(!active);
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
        if (disposed || user == null || user.getId() == null) return;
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

    private record LibraryItems(List<Playlist> playlists, List<SearchResult> favorites) {}

    private void refreshHome() {
        if (disposed || user == null || user.getId() == null) return;
        long userId = user.getId();
        loadHome(libraryItems, () -> new LibraryItems(
                Factory.INSTANCE.getPlaylistService().getUserPlaylists(userId),
                describe(Factory.INSTANCE.getFavoriteSongService().getFavorites(userId))), items -> {
            collectionItems.getChildren().clear();
            libraryItems.getChildren().clear();
            for (Playlist playlist : items.playlists()) {
                for (VBox box : List.of(collectionItems, libraryItems)) {
                    box.getChildren().add(homeButton(playlist.getName(), () -> openPlaylists(playlist)));
                }
            }
            if (items.playlists().isEmpty()) homeMessage(collectionItems, "main.playlists.empty");
            for (SearchResult song : items.favorites()) libraryItems.getChildren().add(trackButton(song));
            if (libraryItems.getChildren().isEmpty()) homeMessage(libraryItems, "main.library.description");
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
            if (section == libraryItems) homeMessage(collectionItems, "home.failed");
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
        } catch (IOException | RuntimeException e) { showError(LanguageManager.text("account.windowFailed"), e.getMessage()); }
    }

    @FXML private void handleOpenPlaylists() { openPlaylists(null); }

    private void openPlaylists(Playlist selected) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Playlist.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent view = loader.load();
            PlaylistController controller = loader.getController();
            controller.setOnPlay(this::playTrack);
            controller.setUser(user);
            if (selected != null) controller.selectPlaylist(selected);
            Stage stage = new Stage(StageStyle.UNDECORATED);
            stage.setTitle(LanguageManager.text("app.playlists.title"));
            stage.setScene(WindowFrame.scene(stage, view));
            stage.initOwner(userAvatarButton.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setOnHidden(event -> refreshHome());
            stage.show();
        } catch (IOException | RuntimeException e) { showError(LanguageManager.text("main.playlistsUnavailable"), e.getMessage()); }
    }

    @FXML private void handleSearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        if (searchController != null) { searchController.search(query); return; }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Search.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent view = loader.load();
            SearchController controller = loader.getController();
            controller.setOnPlay(this::playTrack);
            controller.setUser(user);
            disposeCenterControllers();
            searchController = controller;
            centerContent.getChildren().setAll(view);
            updateNavigation(false, false);
            controller.search(query);
        } catch (IOException | RuntimeException e) { showError(LanguageManager.text("main.searchUnavailable"), e.getMessage()); }
    }

    @FXML private void handleDiscover() {
        if (disposed || discoverController != null) return;
        ResourceBundle bundle = ResourceBundle.getBundle("sk.upjs.ics.discover", LanguageManager.getLocale());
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
