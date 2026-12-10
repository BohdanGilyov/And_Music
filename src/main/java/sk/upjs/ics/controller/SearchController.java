package sk.upjs.ics.controller;

import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.SearchService;
import sk.upjs.ics.ui.ThemeManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class SearchController {
    @FXML private Label queryLabel;
    @FXML private Label searchStatusLabel;
    @FXML private VBox searchResultsContainer;

    private Task<SearchService.Results> activeSearch;
    private final List<Task<?>> playlistTasks = new ArrayList<>();
    private Consumer<SearchResult> onPlay = track -> {};
    private User user;
    private boolean disposed;

    public void setUser(User user) { this.user = user; }
    public void setOnPlay(Consumer<SearchResult> onPlay) { this.onPlay = onPlay; }
    @FXML private void initialize() { searchStatusLabel.setText("Search PostgreSQL and Jamendo."); }

    public void search(String rawQuery) {
        if (disposed) return;
        cancelSearch();
        String query = rawQuery == null ? "" : rawQuery.trim();
        queryLabel.setText(query.isEmpty() ? "Search results" : "Results for \"" + query + "\"");
        searchResultsContainer.getChildren().clear();
        if (query.isEmpty()) { searchStatusLabel.setText("Enter a song, artist or album name."); return; }
        searchStatusLabel.setText("Searching...");
        Task<SearchService.Results> task = new Task<>() {
            @Override protected SearchService.Results call() throws Exception {
                return Factory.INSTANCE.getSearchService().search(query);
            }
        };
        activeSearch = task;
        task.setOnSucceeded(event -> {
            if (disposed || activeSearch != task) return;
            SearchService.Results results = task.getValue();
            searchStatusLabel.setText((results.tracks().isEmpty() ? "No tracks found." :
                    "Found " + results.tracks().size() + " tracks.")
                    + (results.jamendoUnavailable() ? " Jamendo unavailable; showing local results." : ""));
            results.tracks().forEach(track -> searchResultsContainer.getChildren().add(createTrackRow(track)));
            activeSearch = null;
        });
        task.setOnFailed(event -> {
            if (disposed || activeSearch != task) return;
            searchStatusLabel.setText("Search failed: " + message(task.getException()));
            activeSearch = null;
        });
        start(task, "music-search");
    }

    private HBox createTrackRow(SearchResult track) {
        Label title = new Label(display(track.title(), "Untitled track"));
        title.setStyle("-fx-text-fill: -music-text; -fx-font-size: 14px; -fx-font-weight: bold;");
        title.setWrapText(true);
        String detail = display(track.artist(), "Unknown artist");
        if (track.album() != null && !track.album().isBlank()) detail += " | " + track.album();
        detail += track.songId() == null ? " | Jamendo" : " | Saved in database";
        Label metadata = new Label(detail);
        metadata.setStyle("-fx-text-fill: -music-muted; -fx-font-size: 12px;");
        metadata.setWrapText(true);
        VBox info = new VBox(4, title, metadata);
        info.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(info, Priority.ALWAYS);
        Integer seconds = track.durationSeconds();
        Label duration = new Label(seconds == null ? "N/A" : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
        duration.setStyle("-fx-text-fill: -music-secondary;");
        Button play = new Button("Play");
        play.setDisable(!track.playable());
        play.setStyle("-fx-background-color: -music-accent; -fx-text-fill: -music-on-accent; -fx-background-radius: 16;");
        play.setOnAction(event -> onPlay.accept(track));
        Button add = new Button("Add to playlist");
        add.setStyle("-fx-background-color: -music-accent-soft; -fx-text-fill: -music-accent-text; -fx-background-radius: 16;");
        add.setOnAction(event -> choosePlaylist(track, add));
        HBox row = new HBox(12, info, duration, add, play);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle("-fx-background-color: -music-surface; -fx-background-radius: 10; -fx-border-color: -music-border; -fx-border-radius: 10;");
        return row;
    }

    private void choosePlaylist(SearchResult track, Button button) {
        if (user == null || user.getId() == null) { searchStatusLabel.setText("Sign in first."); return; }
        long userId = user.getId();
        button.setDisable(true);
        searchStatusLabel.setText("Loading playlists...");
        Task<List<Playlist>> task = new Task<>() {
            @Override protected List<Playlist> call() {
                return Factory.INSTANCE.getPlaylistService().getUserPlaylists(userId);
            }
        };
        playlistTasks.add(task);
        task.setOnSucceeded(event -> {
            playlistTasks.remove(task);
            if (disposed) return;
            button.setDisable(false);
            List<Playlist> playlists = task.getValue();
            if (playlists.isEmpty()) { searchStatusLabel.setText("Create a playlist first."); return; }
            Dialog<Playlist> dialog = new Dialog<>();
            ThemeManager.apply(dialog.getDialogPane());
            dialog.initOwner(searchResultsContainer.getScene().getWindow());
            dialog.setTitle("Add to playlist");
            dialog.setHeaderText("Choose a playlist for \"" + track.title() + "\".");
            ButtonType addType = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(addType, ButtonType.CANCEL);
            ListView<Playlist> list = new ListView<>(FXCollections.observableArrayList(playlists));
            list.setPrefHeight(Math.min(320, playlists.size() * 42.0));
            list.setCellFactory(view -> new ListCell<>() {
                @Override protected void updateItem(Playlist item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getName() + (item.isPublic() ? " | Public" : ""));
                }
            });
            list.getSelectionModel().selectFirst();
            dialog.getDialogPane().setContent(list);
            dialog.setResultConverter(type -> type == addType ? list.getSelectionModel().getSelectedItem() : null);
            dialog.showAndWait().ifPresent(playlist -> { if (!disposed) saveTrack(track, playlist, userId, button); });
        });
        task.setOnFailed(event -> failed(task, button));
        start(task, "load-playlists");
    }

    private void saveTrack(SearchResult track, Playlist playlist, long userId, Button button) {
        button.setDisable(true);
        searchStatusLabel.setText("Adding track...");
        Task<Void> task = new Task<>() {
            @Override protected Void call() throws Exception {
                long songId = Factory.INSTANCE.getPlaybackService().resolveSong(userId, track).getId();
                Factory.INSTANCE.getPlaylistService().addSong(userId, playlist.getId(), songId);
                return null;
            }
        };
        playlistTasks.add(task);
        task.setOnSucceeded(event -> {
            playlistTasks.remove(task);
            if (disposed) return;
            button.setDisable(false);
            button.setText("Added");
            searchStatusLabel.setText("Added to \"" + playlist.getName() + "\".");
        });
        task.setOnFailed(event -> failed(task, button));
        start(task, "add-to-playlist");
    }

    private void failed(Task<?> task, Button button) {
        playlistTasks.remove(task);
        if (disposed) return;
        button.setDisable(false);
        searchStatusLabel.setText("Playlist operation failed: " + message(task.getException()));
    }
    private void cancelSearch() {
        if (activeSearch != null) activeSearch.cancel();
        activeSearch = null;
    }
    public void dispose() {
        disposed = true;
        cancelSearch();
        for (Task<?> task : new ArrayList<>(playlistTasks)) task.cancel();
        playlistTasks.clear();
    }
    private void start(Task<?> task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }
    private String message(Throwable error) { return error == null || error.getMessage() == null ? "Unknown error" : error.getMessage(); }
    private String display(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
}
