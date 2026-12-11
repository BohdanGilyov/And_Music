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
            songListView.getItems().setAll(Factory.INSTANCE.getFavoriteSongService().getFavorites(user.getId()));
            songListView.refresh();
            updateEmpty();
            statusLabel.setText(sk.upjs.ics.ui.MusicUpdateText.text("favorites"));
        } catch (RuntimeException error) {
            songListView.getItems().clear();
            updateEmpty();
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
        try {
            if (favoritesView) {
                Factory.INSTANCE.getFavoriteSongService().removeFavorite(user.getId(), song.getId());
            } else {
                Playlist selected = playlistListView.getSelectionModel().getSelectedItem();
                if (selected == null) return;
                playlistService.removeSong(user.getId(), selected.getId(), song.getId());
            }
            songListView.getItems().remove(song);
            updateEmpty();
            statusLabel.setText(sk.upjs.ics.ui.MusicUpdateText.text("playlist.removed"));
        } catch (RuntimeException error) { showOperationError(error); }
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
            List<SearchResult> tracks = songListView.getItems().stream()
                    .map(Factory.INSTANCE.getSearchService()::describe).toList();
            onPlay.accept(track, tracks);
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
            songsEmptyLabel.setText(sk.upjs.ics.ui.UiText.error(e));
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
