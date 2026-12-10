package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;
import sk.upjs.ics.ui.LanguageManager;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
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
import java.util.Locale;
import java.util.Objects;

public class MainController {

    @FXML
    private Button themeButton;

    @FXML
    private ComboBox<String> languageBox;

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

    private AudioPlayer audioPlayer = new AudioPlayer();
    private SearchController searchController;

    @FXML
    private void initialize() {
        ThemeManager.bindToggle(themeButton);
        languageBox.getItems().setAll(
                LanguageManager.text("language.english"),
                LanguageManager.text("language.slovak"),
                LanguageManager.text("language.ukrainian"));
        languageBox.setValue(languageForCurrentLocale());
        audioPlayer.setErrorHandler(this::showPlaybackError);
    }

    public void setUser(User user) {
        this.user = Objects.requireNonNull(user, "user");
        String username = user.getUsername();
        greetingLabel.setText(LanguageManager.text("main.greeting",
                username == null || username.isBlank()
                        ? LanguageManager.text("main.listener") : username));
        roleLabel.setText(user.getRole() == null
                ? LanguageManager.text("role.unknown")
                : LanguageManager.text("role."
                + user.getRole().name().toLowerCase(Locale.ROOT)));
        userAvatarButton.setText(getAvatarInitials(username));
    }

    public User getUser() {
        return user;
    }

    @FXML
    private void handleLanguageChanged() {
        int selected = languageBox.getSelectionModel().getSelectedIndex();
        if (selected < 0) {
            return;
        }
        String languageCode = switch (selected) {
            case 0 -> "en";
            case 1 -> "sk";
            case 2 -> "uk";
            default -> throw new IllegalStateException("Unexpected language selection.");
        };
        if (languageCode.equals(LanguageManager.getLanguageCode())) {
            return;
        }

        String query = searchField.getText();
        boolean showingSearch = searchController != null;
        String trackTitle = currentTrackTitleLabel.getText();
        String trackArtist = currentTrackArtistLabel.getText();
        SearchController previousSearchController = searchController;
        try {
            LanguageManager.setLanguage(languageCode);
        } catch (IllegalStateException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
            LanguageManager.localizeAlertButtons(alert);
            alert.setTitle(LanguageManager.text("language.saveFailed"));
            alert.setHeaderText(LanguageManager.text("language.saveFailed"));
            alert.showAndWait();
            languageBox.setValue(languageForCurrentLocale());
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Main.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent mainView = loader.load();
            MainController controller = loader.getController();
            controller.setUser(user);
            controller.audioPlayer = audioPlayer;
            controller.audioPlayer.setErrorHandler(controller::showPlaybackError);
            controller.currentTrackTitleLabel.setText(trackTitle);
            controller.currentTrackArtistLabel.setText(trackArtist);

            if (previousSearchController != null) {
                previousSearchController.dispose();
            }
            Stage stage = (Stage) userAvatarButton.getScene().getWindow();
            stage.setScene(ThemeManager.createScene(mainView));
            if (showingSearch) {
                controller.searchField.setText(query);
                controller.handleSearch();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not reload the main screen.", e);
        }
    }

    private String languageForCurrentLocale() {
        return switch (LanguageManager.getLanguageCode()) {
            case "sk" -> LanguageManager.text("language.slovak");
            case "uk" -> LanguageManager.text("language.ukrainian");
            default -> LanguageManager.text("language.english");
        };
    }

    @FXML
    private void handleOpenUserInfo() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/sk/upjs/ics/Userinfo.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent userInfoView = loader.load();
            UserInfoController controller = loader.getController();
            controller.setUser(user);

            Stage userInfoStage = new Stage();
            userInfoStage.setTitle(LanguageManager.text("app.account.title"));
            userInfoStage.setScene(ThemeManager.createScene(userInfoView));
            userInfoStage.initOwner(userAvatarButton.getScene().getWindow());
            userInfoStage.initModality(Modality.WINDOW_MODAL);
            userInfoStage.setResizable(false);
            userInfoStage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
            LanguageManager.localizeAlertButtons(alert);
            alert.setTitle(LanguageManager.text("account.windowFailed"));
            alert.setHeaderText(LanguageManager.text("account.openAccountFailed"));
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
            loader.setResources(LanguageManager.getBundle());
            Parent playlistView = loader.load();
            PlaylistController controller = loader.getController();
            controller.setUser(user);

            Stage playlistStage = new Stage();
            playlistStage.setTitle(LanguageManager.text("app.playlists.title"));
            playlistStage.setScene(ThemeManager.createScene(playlistView));
            playlistStage.initOwner(userAvatarButton.getScene().getWindow());
            playlistStage.initModality(Modality.WINDOW_MODAL);
            playlistStage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
            LanguageManager.localizeAlertButtons(alert);
            alert.setTitle(LanguageManager.text("main.playlistsUnavailable"));
            alert.setHeaderText(LanguageManager.text("main.openPlaylistsFailed"));
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        } catch (RuntimeException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
            LanguageManager.localizeAlertButtons(alert);
            alert.setTitle(LanguageManager.text("main.playlistsUnavailable"));
            alert.setHeaderText(LanguageManager.text("main.openPlaylistsFailed"));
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
            loader.setResources(LanguageManager.getBundle());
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
        currentTrackTitleLabel.setText(LanguageManager.text("player.failed"));
        currentTrackArtistLabel.setText(error.getMessage() == null
                ? LanguageManager.text("player.failed.detail")
                : error.getMessage());
    }

    private void showSearchPageError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        ThemeManager.apply(alert.getDialogPane());
        LanguageManager.localizeAlertButtons(alert);
        alert.setTitle(LanguageManager.text("main.searchUnavailable"));
        alert.setHeaderText(LanguageManager.text("main.openSearchFailed"));
        alert.setContentText(message);
        alert.showAndWait();
    }
}