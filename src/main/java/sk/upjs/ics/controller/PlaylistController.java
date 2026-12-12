package sk.upjs.ics.controller;

import sk.upjs.ics.ui.WindowFrame;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;
import javafx.stage.Window;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import sk.upjs.ics.model.SearchResult;
import java.util.List;
import java.util.function.BiConsumer;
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
    @FXML private Button favoritesButton;
    private BiConsumer<SearchResult, List<SearchResult>> onPlay;
    private boolean favoritesView;
    private User user;
    private final PlaylistService playlistService = Factory.INSTANCE.getPlaylistService();

    @FXML
    private void initialize() {
        favoritesButton.setText(sk.upjs.ics.ui.MusicUpdateText.text("favorites"));
        favoritesButton.setGraphic(sk.upjs.ics.ui.Icons.create(sk.upjs.ics.ui.Icons.Symbol.HEART));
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
                setText(null);
                setGraphic(null);
                if (!empty && song != null) {
                    String title = song.getTitle() == null
                            ? LanguageManager.text("playlist.untitled") : song.getTitle();
                    Integer duration = song.getDurationSeconds();
                    Label label = new Label(duration == null ? title : title + "  •  " + formatDuration(duration));
                    label.setStyle("-fx-text-fill: -music-text;");
                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);
                    Button remove = new Button(favoritesView ? "♥" : "×");
                    remove.setStyle("-fx-background-color: transparent; -fx-text-fill: #e34d76; -fx-font-size: 20px; -fx-cursor: hand;");
                    remove.setTooltip(new javafx.scene.control.Tooltip(sk.upjs.ics.ui.MusicUpdateText.text(
                            favoritesView ? "favorite.remove" : "playlist.remove")));
                    remove.setOnMouseClicked(e -> e.consume());
                    remove.setOnAction(e -> removeSong(song));
                    HBox row = new HBox(8, label, spacer, remove);
                    row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                    setGraphic(row);
                }
            }
        });
        playlistListView.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldPlaylist, selectedPlaylist) ->
                        showPlaylist(selectedPlaylist));
    }

    public void setOnPlay(BiConsumer<SearchResult, List<SearchResult>> onPlay) {
        this.onPlay = Objects.requireNonNull(onPlay);
    }

    // The search page and the player use the same playlist picker.
    static Optional<Playlist> choosePlaylist(Window owner, String title, List<Playlist> playlists) {
        Dialog<Playlist> dialog = new Dialog<>();
        dialog.initOwner(owner);
        WindowFrame.style(dialog);
        dialog.setTitle(LanguageManager.text("search.add"));
        dialog.setHeaderText(sk.upjs.ics.ui.MusicUpdateText.text("playlist.choose") + ": " + title);
        ListView<Playlist> list = new ListView<>(FXCollections.observableArrayList(playlists));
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
        return dialog.showAndWait();
    }

    @FXML public void showFavorites() {
        if (!hasSavedUser()) return;
        playlistListView.getSelectionModel().clearSelection();
        favoritesView = true;
        playlistNameField.setText(sk.upjs.ics.ui.MusicUpdateText.text("favorites"));
        playlistNameField.setDisable(true);
        publicCheckBox.setSelected(false);
        publicCheckBox.setDisable(true);
        saveButton.setDisable(true);
        deleteButton.setDisable(true);
        try {
            List<Song> favorites = Factory.INSTANCE.getFavoriteSongService().getFavorites(user.getId());
            songListView.getItems().setAll(favorites);
            songListView.refresh();
            updateEmpty();
            statusLabel.setText(sk.upjs.ics.ui.MusicUpdateText.text("favorites"));
        } catch (RuntimeException error) {
            showOperationError(error);
        }
    }

    private void updateEmpty() {
        boolean empty = songListView.getItems().isEmpty();
        songsEmptyLabel.setText(LanguageManager.text("playlist.noSongs"));
        songsEmptyLabel.setVisible(empty);
        songsEmptyLabel.setManaged(empty);
    }

    private void removeSong(Song song) {
        if (!hasSavedUser()) return;
        Playlist selected = playlistListView.getSelectionModel().getSelectedItem();
        if (!favoritesView && selected == null) return;
        try {
            if (favoritesView) {
                Factory.INSTANCE.getFavoriteSongService().removeFavorite(user.getId(), song.getId());
            } else {
                playlistService.removeSong(user.getId(), selected.getId(), song.getId());
            }
            songListView.getItems().remove(song);
            updateEmpty();
            statusLabel.setText(sk.upjs.ics.ui.MusicUpdateText.text("playlist.removed"));
        } catch (RuntimeException error) {
            showOperationError(error);
        }
    }

    @FXML private void handlePlaySong() {
        playSong(songListView.getSelectionModel().getSelectedItem());
    }

    private void playSong(Song song) {
        if (song == null || onPlay == null) return;
        try {
            List<SearchResult> tracks = Factory.INSTANCE.getSearchService().describeAll(songListView.getItems());
            var track = tracks.stream().filter(item -> song.getId().equals(item.songId())).findFirst().orElse(null);
            if (track == null || !track.playable()) {
                statusLabel.setText(LanguageManager.text("player.failed.detail"));
                return;
            }
            onPlay.accept(track, tracks);
            handleClose();
        } catch (RuntimeException error) {
            showOperationError(error);
        }
    }

    public void setUser(User user, Playlist initial, boolean favorites) {
        this.user = user;
        loadPlaylists(initial, favorites, null);
    }

    @FXML
    private void handleCreatePlaylist() {
        if (!hasSavedUser()) return;
        String name = newPlaylistNameField.getText();
        try {
            Playlist created = playlistService.createPlaylist(user.getId(), name);
            newPlaylistNameField.clear();
            loadPlaylists(created, false, "playlist.created");
        } catch (RuntimeException error) {
            showOperationError(error);
        }
    }

    @FXML
    private void handleSavePlaylist() {
        Playlist selected = playlistListView.getSelectionModel().getSelectedItem();
        if (selected == null || !hasSavedUser()) return;
        String name = playlistNameField.getText();
        boolean visible = publicCheckBox.isSelected();
        try {
            Playlist updated = playlistService.updatePlaylist(user.getId(), selected.getId(), name, visible);
            loadPlaylists(updated, false, "playlist.saved");
        } catch (RuntimeException error) {
            showOperationError(error);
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
            loadPlaylists(null, false, "playlist.deleted");
        } catch (RuntimeException error) {
            showOperationError(error);
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) playlistListView.getScene().getWindow();
        stage.close();
    }

    private void loadPlaylists(Playlist initial, boolean favorites, String message) {
        if (!hasSavedUser()) return;
        try {
            List<Playlist> playlists = playlistService.getUserPlaylists(user.getId());
            playlistListView.getSelectionModel().clearSelection();
            playlistListView.setItems(FXCollections.observableArrayList(playlists));
            statusLabel.setText(LanguageManager.text(playlists.isEmpty() ? "playlist.none" : "playlist.select"));
            if (favorites) showFavorites();
            else if (initial != null) selectPlaylist(initial);
            if (message != null) statusLabel.setText(LanguageManager.text(message));
        } catch (RuntimeException error) {
            showOperationError(error);
        }
    }

    private void showPlaylist(Playlist playlist) {
        favoritesView = false;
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
        statusLabel.setText(LanguageManager.text("playlist.editing", playlist.getName()));
        try {
            List<Song> songs = playlistService.getPlaylistSongs(user.getId(), playlist.getId());
            songListView.getItems().setAll(songs);
            updateEmpty();
        } catch (RuntimeException error) {
            showOperationError(error);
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

    private void showOperationError(Throwable error) {
        statusLabel.setText(sk.upjs.ics.ui.UiText.error(error));
        java.util.logging.Logger.getLogger(PlaylistController.class.getName())
                .log(java.util.logging.Level.WARNING, "Playlist operation failed", error);
    }

    private String formatDuration(int seconds) {
        if (seconds < 0) {
            return LanguageManager.text("playlist.notAvailable");
        }
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
