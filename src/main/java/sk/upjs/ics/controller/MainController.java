package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.media.MediaException;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import sk.upjs.ics.model.User;
import sk.upjs.ics.player.AudioPlayer;

import java.io.IOException;
import java.util.Objects;

public class MainController {

    @FXML
    private Button themeButton;

    @FXML
    private void handleToggleTheme() {
        ThemeManager.toggle();
    }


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
    private StackPane centerContent;

    @FXML
    private Node homeContent;

    @FXML
    private Label currentTrackTitleLabel;

    @FXML
    private Label currentTrackArtistLabel;

    private final AudioPlayer audioPlayer = new AudioPlayer();
    private SearchController searchController;

    @FXML
    private void initialize() {
        ThemeManager.bindToggle(themeButton);
        audioPlayer.setErrorHandler(this::showPlaybackError);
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
            userInfoStage.setScene(ThemeManager.createScene(userInfoView));
            userInfoStage.initOwner(userAvatarButton.getScene().getWindow());
            userInfoStage.initModality(Modality.WINDOW_MODAL);
            userInfoStage.setResizable(false);
            userInfoStage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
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
            playlistStage.setScene(ThemeManager.createScene(playlistView));
            playlistStage.initOwner(userAvatarButton.getScene().getWindow());
            playlistStage.initModality(Modality.WINDOW_MODAL);
            playlistStage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
            alert.setTitle("Playlists unavailable");
            alert.setHeaderText("Could not open your playlists.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        } catch (RuntimeException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
            alert.setTitle("Playlists unavailable");
            alert.setHeaderText("Could not open your playlists.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    @FXML
    private void handleSearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        if (query.isEmpty()) {
            showHomeContent();
            return;
        }

        var searchResource = getClass().getResource("/sk/upjs/ics/Search.fxml");
        if (searchResource == null) {
            showSearchPageError("Could not find Search.fxml.");
            return;
        }

        if (searchController != null) {
            searchController.search(query);
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(searchResource);
            Parent searchView = loader.load();
            SearchController controller = loader.getController();
            controller.setAudioPlayer(audioPlayer, this::updateCurrentTrack);
            controller.setUser(user);
            audioPlayer.setErrorHandler(error -> {
                showPlaybackError(error);
                controller.showPlaybackError(error.getMessage());
            });

            searchController = controller;
            centerContent.getChildren().setAll(searchView);
            controller.search(query);
        } catch (IOException e) {
            showSearchPageError(e.getMessage());
        }
    }

    @FXML
    private void handleHome() {
        searchField.clear();
        showHomeContent();
    }

    private void showHomeContent() {
        if (searchController == null) {
            return;
        }

        searchController.dispose();
        centerContent.getChildren().setAll(homeContent);
        searchController = null;
        audioPlayer.setErrorHandler(this::showPlaybackError);
    }

    private void updateCurrentTrack(String title, String artist) {
        currentTrackTitleLabel.setText(title);
        currentTrackArtistLabel.setText(artist);
    }

    private void showPlaybackError(MediaException error) {
        currentTrackTitleLabel.setText("Playback failed");
        currentTrackArtistLabel.setText(error.getMessage() == null
                ? "The track could not be played."
                : error.getMessage());
    }

    private void showSearchPageError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        ThemeManager.apply(alert.getDialogPane());
        alert.setTitle("Search unavailable");
        alert.setHeaderText("Could not open search results.");
        alert.setContentText(message);
        alert.showAndWait();
    }
}