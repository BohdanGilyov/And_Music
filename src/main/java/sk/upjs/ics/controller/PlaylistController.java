package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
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
                        : playlist.getName() + (playlist.isPublic() ? "  •  Public" : ""));
            }
        });
        songListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Song song, boolean empty) {
                super.updateItem(song, empty);
                if (empty || song == null) {
                    setText(null);
                } else {
                    String title = song.getTitle() == null ? "Untitled track" : song.getTitle();
                    Integer duration = song.getDurationSeconds();
                    setText(duration == null ? title : title + "  •  " + formatDuration(duration));
                }
            }
        });
        playlistListView.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldPlaylist, selectedPlaylist) ->
                        showPlaylist(selectedPlaylist));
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
            statusLabel.setText("Playlist created.");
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
            statusLabel.setText("Playlist changes saved.");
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
        ThemeManager.apply(confirmation.getDialogPane());
        confirmation.initOwner(playlistListView.getScene().getWindow());
        confirmation.setTitle("Delete playlist");
        confirmation.setHeaderText("Delete \"" + selected.getName() + "\"?");
        confirmation.setContentText("This action cannot be undone.");
        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            playlistService.deletePlaylist(user.getId(), selected.getId());
            loadPlaylists();
            statusLabel.setText("Playlist deleted.");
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
            statusLabel.setText("Playlist storage requires a saved user account.");
            return;
        }

        try {
            playlistListView.setItems(FXCollections.observableArrayList(
                    playlistService.getUserPlaylists(user.getId())));
            if (playlistListView.getItems().isEmpty()) {
                statusLabel.setText("No playlists yet. Create your first playlist.");
            } else {
                statusLabel.setText("Select a playlist to view or edit it.");
            }
        } catch (UnsupportedOperationException e) {
            playlistListView.setItems(FXCollections.observableArrayList());
            statusLabel.setText("Playlist storage is not implemented in the DAO yet.");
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
            songsEmptyLabel.setText("Select a playlist to view its songs.");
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
            songsEmptyLabel.setText("This playlist has no songs yet.");
            statusLabel.setText("Editing \"" + playlist.getName() + "\".");
        } catch (UnsupportedOperationException e) {
            songsEmptyLabel.setText("Song loading is not implemented in the DAO yet.");
            statusLabel.setText("Could not load playlist songs.");
        } catch (IllegalArgumentException e) {
            songsEmptyLabel.setText(e.getMessage());
            statusLabel.setText("Could not load playlist songs.");
        }
    }

    private boolean hasSavedUser() {
        if (user == null || user.getId() == null || user.getId() <= 0) {
            statusLabel.setText("A saved user account is required to manage playlists.");
            return false;
        }
        return true;
    }

    private void selectPlaylist(Playlist playlist) {
        for (Playlist item : playlistListView.getItems()) {
            if (Objects.equals(item.getId(), playlist.getId())) {
                playlistListView.getSelectionModel().select(item);
                return;
            }
        }
    }

    private void showOperationError(RuntimeException error) {
        statusLabel.setText(error.getMessage() == null
                ? "Playlist operation failed."
                : error.getMessage());
    }

    private String formatDuration(int seconds) {
        if (seconds < 0) {
            return "N/A";
        }
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
