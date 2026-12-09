package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;

import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.media.MediaException;
import sk.upjs.ics.Factory;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.User;
import sk.upjs.ics.player.AudioPlayer;
import sk.upjs.ics.service.MusicService;
import sk.upjs.ics.service.PlaylistService;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;

public class SearchController {

    @FXML
    private Label queryLabel;

    @FXML
    private Label searchStatusLabel;

    @FXML
    private VBox searchResultsContainer;

    private Task<List<JamendoTrack>> activeSearchTask;
    private final List<Task<?>> activePlaylistTasks = new ArrayList<>();
    private AudioPlayer audioPlayer;
    private User user;
    private final PlaylistService playlistService = Factory.INSTANCE.getPlaylistService();
    private BiConsumer<String, String> onTrackStarted = (title, artist) -> { };

    public void setAudioPlayer(
            AudioPlayer audioPlayer,
            BiConsumer<String, String> onTrackStarted) {
        this.audioPlayer = Objects.requireNonNull(audioPlayer, "audioPlayer");
        this.onTrackStarted = Objects.requireNonNull(onTrackStarted, "onTrackStarted");
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void search(String query) {
        performSearch(query);
    }

    public void dispose() {
        cancelActiveSearch();
        for (Task<?> task : new ArrayList<>(activePlaylistTasks)) {
            task.cancel();
        }
        activePlaylistTasks.clear();
    }

    public void showPlaybackError(String message) {
        String detail = message == null ? "The track could not be played." : message;
        searchStatusLabel.setText("Playback failed: " + detail);
    }

    @FXML
    private void initialize() {
        searchStatusLabel.setText("Search Jamendo's catalog.");
    }

    private void performSearch(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        queryLabel.setText(query.isEmpty() ? "Search results" : "Results for \"" + query + "\"");
        if (query.isEmpty()) {
            cancelActiveSearch();
            searchResultsContainer.getChildren().clear();
            searchStatusLabel.setText("Please enter a song or artist name.");
            return;
        }

        cancelActiveSearch();
        searchResultsContainer.getChildren().clear();
        searchStatusLabel.setText("Searching...");

        final MusicService musicService;
        try {
            musicService = Factory.INSTANCE.getMusicService();
        } catch (IllegalStateException e) {
            searchStatusLabel.setText("Search is unavailable: " + e.getMessage());
            return;
        }

        Task<List<JamendoTrack>> searchTask = new Task<>() {
            @Override
            protected List<JamendoTrack> call() throws Exception {
                return musicService.search(query);
            }
        };
        activeSearchTask = searchTask;

        searchTask.setOnSucceeded(event -> {
            if (activeSearchTask != searchTask) {
                return;
            }

            List<JamendoTrack> tracks = searchTask.getValue();
            if (tracks.isEmpty()) {
                searchStatusLabel.setText("No tracks found.");
            } else {
                searchStatusLabel.setText("Found " + tracks.size() + " tracks.");
                tracks.forEach(track ->
                        searchResultsContainer.getChildren().add(createTrackRow(track)));
            }
            activeSearchTask = null;
        });

        searchTask.setOnFailed(event -> {
            if (activeSearchTask != searchTask) {
                return;
            }

            Throwable error = searchTask.getException();
            String detail = error == null || error.getMessage() == null
                    ? "Unknown error"
                    : error.getMessage();
            searchStatusLabel.setText("Search failed: " + detail);
            activeSearchTask = null;
        });

        searchTask.setOnCancelled(event -> {
            if (activeSearchTask == searchTask) {
                searchStatusLabel.setText("Search cancelled.");
                activeSearchTask = null;
            }
        });

        Thread searchThread = new Thread(searchTask, "jamendo-search");
        searchThread.setDaemon(true);
        searchThread.start();
    }

    private void cancelActiveSearch() {
        if (activeSearchTask != null && activeSearchTask.isRunning()) {
            activeSearchTask.cancel();
        }
        activeSearchTask = null;
    }

    private HBox createTrackRow(JamendoTrack track) {
        VBox trackDetails = new VBox(4.0);
        Label nameLabel = new Label(displayValue(track.name(), "Untitled track"));
        nameLabel.setStyle("-fx-text-fill: -music-text; -fx-font-size: 14px; -fx-font-weight: bold;");
        nameLabel.setWrapText(true);

        String metadata = displayValue(track.artistName(), "Unknown artist");
        if (track.albumName() != null && !track.albumName().isBlank()) {
            metadata += "  |  " + track.albumName();
        }
        Label metadataLabel = new Label(metadata);
        metadataLabel.setStyle("-fx-text-fill: -music-muted; -fx-font-size: 12px;");
        metadataLabel.setWrapText(true);
        trackDetails.getChildren().addAll(nameLabel, metadataLabel);
        trackDetails.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(trackDetails, Priority.ALWAYS);

        Region spacer = new Region();
        Label durationLabel = new Label(formatDuration(track.duration()));
        durationLabel.setStyle("-fx-text-fill: -music-secondary; -fx-font-size: 12px;");

        Button playButton = new Button("Play");
        playButton.setDisable(track.audio() == null || track.audio().isBlank());
        playButton.setStyle("-fx-background-color: -music-accent; -fx-text-fill: -music-on-accent;"
                + "-fx-font-weight: bold; -fx-background-radius: 16; -fx-cursor: hand;");
        playButton.setOnAction(event -> playTrack(track));

        Button addButton = new Button("Add to playlist");
        addButton.setStyle("-fx-background-color: -music-accent-soft; -fx-text-fill: -music-accent-text;"
                + "-fx-background-radius: 16; -fx-cursor: hand;");
        addButton.setOnAction(event -> choosePlaylist(track, addButton));

        HBox row = new HBox(12.0, trackDetails, spacer, durationLabel, addButton, playButton);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: -music-surface; -fx-background-radius: 10;"
                + "-fx-border-color: #292932; -fx-border-radius: 10;");
        row.setPadding(new Insets(12.0, 16.0, 12.0, 16.0));
        return row;
    }

    private void choosePlaylist(JamendoTrack track, Button addButton) {
        if (user == null || user.getId() == null || user.getId() <= 0) {
            searchStatusLabel.setText("Sign in with a saved account to use playlists.");
            return;
        }

        addButton.setText("Add to playlist");
        addButton.setDisable(true);
        searchStatusLabel.setText("Loading your playlists...");

        Task<List<Playlist>> task = new Task<>() {
            @Override
            protected List<Playlist> call() {
                return playlistService.getUserPlaylists(user.getId());
            }
        };
        activePlaylistTasks.add(task);

        task.setOnSucceeded(event -> {
            activePlaylistTasks.remove(task);
            addButton.setDisable(false);
            List<Playlist> playlists = task.getValue();
            if (playlists.isEmpty()) {
                searchStatusLabel.setText("No playlists found. Create a playlist first.");
                return;
            }

            Dialog<Playlist> dialog = new Dialog<>();
            ThemeManager.apply(dialog.getDialogPane());
            dialog.setTitle("Add to playlist");
            dialog.initOwner(searchResultsContainer.getScene().getWindow());
            dialog.setHeaderText("Choose a playlist for \"" + track.name() + "\".");
            ButtonType addButtonType = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(addButtonType, ButtonType.CANCEL);

            ListView<Playlist> playlistChoices = new ListView<>(
                    FXCollections.observableArrayList(playlists));
            playlistChoices.setPrefHeight(Math.min(320.0, playlists.size() * 42.0));
            playlistChoices.setCellFactory(list -> new ListCell<>() {
                @Override
                protected void updateItem(Playlist playlist, boolean empty) {
                    super.updateItem(playlist, empty);
                    setText(empty || playlist == null
                            ? null
                            : playlist.getName()
                            + (playlist.isPublic() ? "  •  Public" : ""));
                }
            });
            playlistChoices.getSelectionModel().selectFirst();
            dialog.getDialogPane().setContent(playlistChoices);
            dialog.setResultConverter(button ->
                    button == addButtonType
                            ? playlistChoices.getSelectionModel().getSelectedItem()
                            : null);
            dialog.showAndWait().ifPresent(
                    playlist -> saveTrackToPlaylist(track, playlist, addButton));
        });

        task.setOnFailed(event -> {
            activePlaylistTasks.remove(task);
            addButton.setDisable(false);
            searchStatusLabel.setText("Could not load playlists: "
                    + errorMessage(task.getException()));
        });

        task.setOnCancelled(event -> {
            activePlaylistTasks.remove(task);
            addButton.setDisable(false);
        });
        startPlaylistTask(task, "load-playlists");
    }

    private void saveTrackToPlaylist(
            JamendoTrack track,
            Playlist playlist,
            Button addButton) {
        if (playlist.getId() == null) {
            searchStatusLabel.setText("The selected playlist has no saved ID.");
            return;
        }

        addButton.setDisable(true);
        searchStatusLabel.setText("Adding track to \"" + playlist.getName() + "\"...");
        long userId = user.getId();
        long playlistId = playlist.getId();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws SQLException {
                long songId = Factory.INSTANCE.getMusicService().importTrack(track);
                playlistService.addSong(userId, playlistId, songId);
                return null;
            }
        };
        activePlaylistTasks.add(task);

        task.setOnSucceeded(event -> {
            activePlaylistTasks.remove(task);
            addButton.setDisable(false);
            addButton.setText("Added");
            searchStatusLabel.setText("Added \"" + track.name()
                    + "\" to \"" + playlist.getName() + "\".");
        });

        task.setOnFailed(event -> {
            activePlaylistTasks.remove(task);
            addButton.setDisable(false);
            searchStatusLabel.setText("Could not add track: "
                    + errorMessage(task.getException()));
        });

        task.setOnCancelled(event -> {
            activePlaylistTasks.remove(task);
            addButton.setDisable(false);
        });
        startPlaylistTask(task, "add-track-to-playlist");
    }

    private void startPlaylistTask(Task<?> task, String threadName) {
        Thread thread = new Thread(task, threadName);
        thread.setDaemon(true);
        thread.start();
    }

    private String errorMessage(Throwable error) {
        return error == null || error.getMessage() == null
                ? "Unknown error"
                : error.getMessage();
    }

    private void playTrack(JamendoTrack track) {
        String title = displayValue(track.name(), "Untitled track");
        String artist = displayValue(track.artistName(), "Unknown artist");
        try {
            audioPlayer.play(track.audio());
            searchStatusLabel.setText("Playing: " + title);
            onTrackStarted.accept(title, artist);
        } catch (IllegalArgumentException | IllegalStateException | MediaException e) {
            String detail = e.getMessage() == null
                    ? "The track could not be played."
                    : e.getMessage();
            searchStatusLabel.setText("Playback failed: " + detail);
        }
    }

    private String displayValue(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String formatDuration(int durationSeconds) {
        if (durationSeconds <= 0) {
            return "N/A";
        }
        return String.format(Locale.ROOT, "%d:%02d",
                durationSeconds / 60, durationSeconds % 60);
    }
}
