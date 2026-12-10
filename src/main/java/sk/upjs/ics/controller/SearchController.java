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
import sk.upjs.ics.ui.LanguageManager;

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
        String detail = message == null
                ? LanguageManager.text("search.playbackDetail") : message;
        searchStatusLabel.setText(LanguageManager.text("search.playbackFailed", detail));
    }

    @FXML
    private void initialize() {
        searchStatusLabel.setText(LanguageManager.text("search.prompt"));
    }

    private void performSearch(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        queryLabel.setText(query.isEmpty()
                ? LanguageManager.text("search.title")
                : LanguageManager.text("search.resultsFor", query));
        if (query.isEmpty()) {
            cancelActiveSearch();
            searchResultsContainer.getChildren().clear();
            searchStatusLabel.setText(LanguageManager.text("search.enterQuery"));
            return;
        }

        cancelActiveSearch();
        searchResultsContainer.getChildren().clear();
        searchStatusLabel.setText(LanguageManager.text("search.searching"));

        final MusicService musicService;
        try {
            musicService = Factory.INSTANCE.getMusicService();
        } catch (IllegalStateException e) {
            searchStatusLabel.setText(LanguageManager.text("search.unavailable", e.getMessage()));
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
                searchStatusLabel.setText(LanguageManager.text("search.none"));
            } else {
                searchStatusLabel.setText(LanguageManager.text("search.count", tracks.size()));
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
                    ? LanguageManager.text("search.unknownError")
                    : error.getMessage();
            searchStatusLabel.setText(LanguageManager.text("search.failed", detail));
            activeSearchTask = null;
        });

        searchTask.setOnCancelled(event -> {
            if (activeSearchTask == searchTask) {
                searchStatusLabel.setText(LanguageManager.text("search.cancelled"));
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
        Label nameLabel = new Label(displayValue(track.name(),
                LanguageManager.text("search.track.untitled")));
        nameLabel.setStyle("-fx-text-fill: -music-text; -fx-font-size: 14px; -fx-font-weight: bold;");
        nameLabel.setWrapText(true);

        String metadata = displayValue(track.artistName(),
                LanguageManager.text("search.track.unknownArtist"));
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

        Button playButton = new Button(LanguageManager.text("search.play"));
        playButton.setDisable(track.audio() == null || track.audio().isBlank());
        playButton.setStyle("-fx-background-color: -music-accent; -fx-text-fill: -music-on-accent;"
                + "-fx-font-weight: bold; -fx-background-radius: 16; -fx-cursor: hand;");
        playButton.setOnAction(event -> playTrack(track));

        Button addButton = new Button(LanguageManager.text("search.add"));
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
            searchStatusLabel.setText(LanguageManager.text("search.loginRequired"));
            return;
        }

        addButton.setText(LanguageManager.text("search.add"));
        addButton.setDisable(true);
        searchStatusLabel.setText(LanguageManager.text("search.loadingPlaylists"));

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
                searchStatusLabel.setText(LanguageManager.text("search.noPlaylists"));
                return;
            }

            Dialog<Playlist> dialog = new Dialog<>();
            ThemeManager.apply(dialog.getDialogPane());
            dialog.setTitle(LanguageManager.text("search.dialog.addTitle"));
            dialog.initOwner(searchResultsContainer.getScene().getWindow());
            dialog.setHeaderText(LanguageManager.text("search.dialog.choose", track.name()));
            ButtonType addButtonType = new ButtonType(
                    LanguageManager.text("search.dialog.add"), ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelButton = new ButtonType(
                    LanguageManager.text("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(addButtonType, cancelButton);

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
                            + (playlist.isPublic()
                            ? "  •  " + LanguageManager.text("search.public") : ""));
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
            searchStatusLabel.setText(LanguageManager.text(
                    "search.loadPlaylistsFailed", errorMessage(task.getException())));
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
            searchStatusLabel.setText(LanguageManager.text("search.invalidPlaylist"));
            return;
        }

        addButton.setDisable(true);
        searchStatusLabel.setText(LanguageManager.text("search.adding", playlist.getName()));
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
            addButton.setText(LanguageManager.text("search.added"));
            searchStatusLabel.setText(LanguageManager.text(
                    "search.addedTrack", track.name(), playlist.getName()));
        });

        task.setOnFailed(event -> {
            activePlaylistTasks.remove(task);
            addButton.setDisable(false);
            searchStatusLabel.setText(LanguageManager.text(
                    "search.addFailed", errorMessage(task.getException())));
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
                ? LanguageManager.text("search.unknownError")
                : error.getMessage();
    }

    private void playTrack(JamendoTrack track) {
        String title = displayValue(track.name(), LanguageManager.text("search.track.untitled"));
        String artist = displayValue(track.artistName(),
                LanguageManager.text("search.track.unknownArtist"));
        try {
            audioPlayer.play(track.audio());
            searchStatusLabel.setText(LanguageManager.text("search.playing", title));
            onTrackStarted.accept(title, artist);
        } catch (IllegalArgumentException | IllegalStateException | MediaException e) {
            String detail = e.getMessage() == null
                    ? LanguageManager.text("search.playbackDetail")
                    : e.getMessage();
            searchStatusLabel.setText(LanguageManager.text("search.playbackFailed", detail));
        }
    }

    private String displayValue(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String formatDuration(int durationSeconds) {
        if (durationSeconds <= 0) {
            return LanguageManager.text("playlist.notAvailable");
        }
        return String.format(Locale.ROOT, "%d:%02d",
                durationSeconds / 60, durationSeconds % 60);
    }
}
