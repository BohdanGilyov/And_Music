package sk.upjs.ics.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.media.MediaException;
import javafx.scene.text.Text;
import javafx.concurrent.Task;
import javafx.stage.Modality;
import javafx.stage.Stage;
import sk.upjs.ics.Factory;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.User;
import sk.upjs.ics.player.AudioPlayer;
import sk.upjs.ics.service.MusicService;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class MainController {

    @FXML
    private Text greetingLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Button userAvatarButton;

    private User user;

    @FXML
    private TextField searchField;

    @FXML
    private Button searchButton;

    @FXML
    private Label searchStatusLabel;

    @FXML
    private VBox searchResultsContainer;

    @FXML
    private Label currentTrackTitleLabel;

    @FXML
    private Label currentTrackArtistLabel;

    private Task<List<JamendoTrack>> activeSearchTask;
    private final AudioPlayer audioPlayer = new AudioPlayer();

    @FXML
    private void initialize() {
        audioPlayer.setErrorHandler(error -> {
            currentTrackTitleLabel.setText("Playback failed");
            currentTrackArtistLabel.setText(error.getMessage() == null
                    ? "The track could not be played."
                    : error.getMessage());
            searchStatusLabel.setText("Playback failed: " + currentTrackArtistLabel.getText());
        });
    }

    public void setUser(User user) {
        this.user = Objects.requireNonNull(user, "user");
        String username = user.getUsername();
        greetingLabel.setText("Welcome, "
                + (username == null || username.isBlank() ? "listener" : username) + "!");
        roleLabel.setText(user.getRole() == null ? "USER" : user.getRole().name());
        userAvatarButton.setText(getAvatarInitials(username));
    }

    public User getUser() {
        return user;
    }

    @FXML
    private void handleOpenUserInfo() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/sk/upjs/ics/Userinfo.fxml"));
            Parent userInfoView = loader.load();
            UserInfoController controller = loader.getController();
            controller.setUser(user);

            Stage userInfoStage = new Stage();
            userInfoStage.setTitle("Account - &Music");
            userInfoStage.setScene(new Scene(userInfoView));
            userInfoStage.initOwner(userAvatarButton.getScene().getWindow());
            userInfoStage.initModality(Modality.WINDOW_MODAL);
            userInfoStage.setResizable(false);
            userInfoStage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Account window failed");
            alert.setHeaderText("Could not open account information.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private String getAvatarInitials(String username) {
        if (username == null || username.isBlank()) {
            return "U";
        }

        String[] parts = username.trim().split("\\s+");
        if (parts.length > 1) {
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                    .toUpperCase();
        }
        return parts[0].substring(0, 1).toUpperCase();
    }

    @FXML
    private void handleOpenPlaylists() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/sk/upjs/ics/Playlist.fxml"));
            Parent playlistView = loader.load();
            PlaylistController controller = loader.getController();
            controller.setUser(user);

            Stage playlistStage = new Stage();
            playlistStage.setTitle("Your playlists - &Music");
            playlistStage.setScene(new Scene(playlistView));
            playlistStage.initOwner(userAvatarButton.getScene().getWindow());
            playlistStage.initModality(Modality.WINDOW_MODAL);
            playlistStage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Playlists unavailable");
            alert.setHeaderText("Could not open your playlists.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        } catch (RuntimeException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Playlists unavailable");
            alert.setHeaderText("Could not open your playlists.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    @FXML
    private void handleSearch() {
        String query = searchField.getText().trim();

        if (query.isEmpty()) {
            searchResultsContainer.getChildren().clear();
            searchStatusLabel.setText("Please enter a song or artist name.");
            return;
        }

        if (activeSearchTask != null && activeSearchTask.isRunning()) {
            activeSearchTask.cancel();
        }
        activeSearchTask = null;

        searchResultsContainer.getChildren().clear();
        searchStatusLabel.setText("Searching...");
        searchButton.setDisable(true);

        final MusicService musicService;
        try {
            musicService = Factory.INSTANCE.getMusicService();
        } catch (IllegalStateException e) {
            searchStatusLabel.setText("Search is unavailable: " + e.getMessage());
            searchButton.setDisable(false);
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
            searchButton.setDisable(false);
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
            searchButton.setDisable(false);
            activeSearchTask = null;
        });

        searchTask.setOnCancelled(event -> {
            if (activeSearchTask == searchTask) {
                searchStatusLabel.setText("Search cancelled.");
                searchButton.setDisable(false);
                activeSearchTask = null;
            }
        });

        Thread searchThread = new Thread(searchTask, "jamendo-search");
        searchThread.setDaemon(true);
        searchThread.start();
    }

    private HBox createTrackRow(JamendoTrack track) {
        VBox trackDetails = new VBox(4.0);
        Label nameLabel = new Label(displayValue(track.name(), "Untitled track"));
        nameLabel.setStyle("-fx-text-fill: #f4f4f5; -fx-font-size: 14px; -fx-font-weight: bold;");
        nameLabel.setWrapText(true);

        String metadata = displayValue(track.artistName(), "Unknown artist");
        if (track.albumName() != null && !track.albumName().isBlank()) {
            metadata += "  |  " + track.albumName();
        }
        Label metadataLabel = new Label(metadata);
        metadataLabel.setStyle("-fx-text-fill: #9999a5; -fx-font-size: 12px;");
        metadataLabel.setWrapText(true);
        trackDetails.getChildren().addAll(nameLabel, metadataLabel);
        trackDetails.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(trackDetails, Priority.ALWAYS);

        Region spacer = new Region();

        Label durationLabel = new Label(formatDuration(track.duration()));
        durationLabel.setStyle("-fx-text-fill: #b6b6c2; -fx-font-size: 12px;");

        Button playButton = new Button("Play");
        playButton.setDisable(track.audio() == null || track.audio().isBlank());
        playButton.setStyle("-fx-background-color: #8b5cf6; -fx-text-fill: white;"
                + "-fx-font-weight: bold; -fx-background-radius: 16; -fx-cursor: hand;");
        playButton.setOnAction(event -> playTrack(track));

        HBox row = new HBox(12.0, trackDetails, spacer, durationLabel, playButton);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #191920; -fx-background-radius: 10;"
                + "-fx-border-color: #292932; -fx-border-radius: 10;");
        row.setPadding(new Insets(12.0, 16.0, 12.0, 16.0));
        return row;
    }

    private void playTrack(JamendoTrack track) {
        String title = displayValue(track.name(), "Untitled track");
        String artist = displayValue(track.artistName(), "Unknown artist");

        try {
            audioPlayer.play(track.audio());
            currentTrackTitleLabel.setText(title);
            currentTrackArtistLabel.setText(artist);
            searchStatusLabel.setText("Playing: " + title);
        } catch (IllegalArgumentException | IllegalStateException | MediaException e) {
            currentTrackTitleLabel.setText("Playback failed");
            currentTrackArtistLabel.setText(
                    e.getMessage() == null ? "The track could not be played." : e.getMessage());
            searchStatusLabel.setText("Playback failed: " + currentTrackArtistLabel.getText());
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