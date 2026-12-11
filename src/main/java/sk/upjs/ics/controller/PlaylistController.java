package sk.upjs.ics.controller;

import sk.upjs.ics.ui.WindowFrame;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.Song;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.PlaylistService;
import sk.upjs.ics.ui.LanguageManager;

import javafx.scene.input.MouseButton;
import sk.upjs.ics.model.SearchResult;
import java.util.function.Consumer;
import java.util.Objects;
import java.util.Optional;

public class PlaylistController {

    @FXML
    private Label statusLabel;

    @FXML
    private TextField newPlaylistNameField;

    @FXML
    private ListView<Playlist> playlistListView;

    @FXML
    private TextField playlistNameField;

    @FXML
    private CheckBox publicCheckBox;

    @FXML
    private Button saveButton;

    @FXML
    private Button deleteButton;

    @FXML
    private ListView<Song> songListView;

    @FXML
    private Label songsEmptyLabel;

    @FXML private Button playButton;
    private Consumer<SearchResult> onPlay;
    private User user;
    private final PlaylistService playlistService = Factory.INSTANCE.getPlaylistService();

    @FXML
    private void initialize() {
        playlistListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Playlist playlist, boolean empty) {
                super.updateItem(playlist, empty);
                setText(empty || playlist == null
                        ? null
                        : playlist.getName() + (playlist.isPublic()
                        ? "  •  " + LanguageManager.text("search.public") : ""));
            }
        });
        playButton.disableProperty().bind(songListView.getSelectionModel().selectedItemProperty().isNull());
        songListView.setCellFactory(list -> new ListCell<>() {
            {
                setOnMouseClicked(e -> {
                    if (!isEmpty() && e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2)
                        playSong(getItem());
                });
            }
            @Override
            protected void updateItem(Song song, boolean empty) {
                super.updateItem(song, empty);
                if (empty || song == null) {
                    setText(null);
                } else {
                    String title = song.getTitle() == null
                            ? LanguageManager.text("playlist.untitled") : song.getTitle();
                    Integer duration = song.getDurationSeconds();
                    setText(duration == null ? title : title + "  •  " + formatDuration(duration));
                }
            }
        });
        playlistListView.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldPlaylist, selectedPlaylist) ->
                        showPlaylist(selectedPlaylist));
    }

    public void setOnPlay(Consumer<SearchResult> onPlay) {
        this.onPlay = Objects.requireNonNull(onPlay);
    }

    @FXML private void handlePlaySong() {
        playSong(songListView.getSelectionModel().getSelectedItem());
    }

    private void playSong(Song song) {
        if (song == null || onPlay == null) return;
        try {
            SearchResult track = Factory.INSTANCE.getSearchService().describe(song);
            if (!track.playable()) {
                statusLabel.setText(LanguageManager.text("player.failed.detail"));
                return;
            }
            onPlay.accept(track);
            handleClose();
        } catch (RuntimeException e) { showOperationError(e); }
    }

    public void setUser(User user) {
        this.user = user;
        loadPlaylists();
    }

    @FXML
    private void handleCreatePlaylist() {
        if (!hasSavedUser()) {
            return;
        }

        try {
            Playlist created = playlistService.createPlaylist(
                    user.getId(), newPlaylistNameField.getText());
            newPlaylistNameField.clear();
            loadPlaylists();
            selectPlaylist(created);
            statusLabel.setText(LanguageManager.text("playlist.created"));
        } catch (IllegalArgumentException | IllegalStateException
                 | UnsupportedOperationException e) {
            showOperationError(e);
        }
    }

    @FXML
    private void handleSavePlaylist() {
        Playlist selected = playlistListView.getSelectionModel().getSelectedItem();
        if (selected == null || !hasSavedUser()) {
            return;
        }

        try {
            Playlist updated = playlistService.updatePlaylist(
                    user.getId(),
                    selected.getId(),
                    playlistNameField.getText(),
                    publicCheckBox.isSelected());
            loadPlaylists();
            selectPlaylist(updated);
            statusLabel.setText(LanguageManager.text("playlist.saved"));
        } catch (IllegalArgumentException | IllegalStateException
                 | UnsupportedOperationException e) {
            showOperationError(e);
        }
    }

    @FXML
    private void handleDeletePlaylist() {
        Playlist selected = playlistListView.getSelectionModel().getSelectedItem();
        if (selected == null || !hasSavedUser()) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        WindowFrame.style(confirmation);
        LanguageManager.localizeAlertButtons(confirmation);
        confirmation.initOwner(playlistListView.getScene().getWindow());
        confirmation.setTitle(LanguageManager.text("playlist.deleteTitle"));
        confirmation.setHeaderText(LanguageManager.text(
                "playlist.deleteHeader", selected.getName()));
        confirmation.setContentText(LanguageManager.text("playlist.deleteWarning"));
        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isEmpty()
                || result.get().getButtonData() != ButtonBar.ButtonData.OK_DONE) {
            return;
        }

        try {
            playlistService.deletePlaylist(user.getId(), selected.getId());
            loadPlaylists();
            statusLabel.setText(LanguageManager.text("playlist.deleted"));
        } catch (IllegalArgumentException | IllegalStateException
                 | UnsupportedOperationException e) {
            showOperationError(e);
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) playlistListView.getScene().getWindow();
        stage.close();
    }

    private void loadPlaylists() {
        if (!hasSavedUser()) {
            playlistListView.setItems(FXCollections.observableArrayList());
            statusLabel.setText(LanguageManager.text("playlist.savedUserRequired"));
            return;
        }

        try {
            playlistListView.setItems(FXCollections.observableArrayList(
                    playlistService.getUserPlaylists(user.getId())));
            if (playlistListView.getItems().isEmpty()) {
                statusLabel.setText(LanguageManager.text("playlist.none"));
            } else {
                statusLabel.setText(LanguageManager.text("playlist.select"));
            }
        } catch (UnsupportedOperationException e) {
            playlistListView.setItems(FXCollections.observableArrayList());
            statusLabel.setText(LanguageManager.text("playlist.storageUnavailable"));
        }
    }

    private void showPlaylist(Playlist playlist) {
        boolean selected = playlist != null;
        playlistNameField.setDisable(!selected);
        publicCheckBox.setDisable(!selected);
        saveButton.setDisable(!selected);
        deleteButton.setDisable(!selected);
        songListView.getItems().clear();
        songsEmptyLabel.setVisible(true);
        songsEmptyLabel.setManaged(true);

        if (!selected) {
            playlistNameField.clear();
            publicCheckBox.setSelected(false);
            songsEmptyLabel.setText(LanguageManager.text("playlist.selectSongs"));
            return;
        }

        playlistNameField.setText(playlist.getName());
        publicCheckBox.setSelected(playlist.isPublic());
        try {
            songListView.setItems(FXCollections.observableArrayList(
                    playlistService.getPlaylistSongs(user.getId(), playlist.getId())));
            boolean noSongs = songListView.getItems().isEmpty();
            songsEmptyLabel.setVisible(noSongs);
            songsEmptyLabel.setManaged(noSongs);
            songsEmptyLabel.setText(LanguageManager.text("playlist.noSongs"));
            statusLabel.setText(LanguageManager.text("playlist.editing", playlist.getName()));
        } catch (UnsupportedOperationException e) {
            songsEmptyLabel.setText(LanguageManager.text("playlist.songsUnavailable"));
            statusLabel.setText(LanguageManager.text("playlist.loadSongsFailed"));
        } catch (IllegalArgumentException e) {
            songsEmptyLabel.setText(e.getMessage());
            statusLabel.setText(LanguageManager.text("playlist.loadSongsFailed"));
        }
    }

    private boolean hasSavedUser() {
        if (user == null || user.getId() == null || user.getId() <= 0) {
            statusLabel.setText(LanguageManager.text("playlist.userRequired"));
            return false;
        }
        return true;
    }

    public void selectPlaylist(Playlist playlist) {
        for (Playlist item : playlistListView.getItems()) {
            if (Objects.equals(item.getId(), playlist.getId())) {
                playlistListView.getSelectionModel().select(item);
                return;
            }
        }
    }

    private void showOperationError(RuntimeException error) {
        statusLabel.setText(error.getMessage() == null
                ? LanguageManager.text("playlist.operationFailed")
                : error.getMessage());
    }

    private String formatDuration(int seconds) {
        if (seconds < 0) {
            return LanguageManager.text("playlist.notAvailable");
        }
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
