package sk.upjs.ics.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.*;
import sk.upjs.ics.service.*;
import sk.upjs.ics.ui.WindowFrame;
import sk.upjs.ics.ui.UiText;
import sk.upjs.ics.ui.LanguageManager;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class SongManagementController {

    @FXML private ComboBox<Artist> artistComboBox;
    @FXML private ListView<Song> songListView;

    @FXML private TextField titleField;
    @FXML private TextField coverUrlField;
    @FXML private TextField durationField;

    @FXML private ComboBox<Album> albumComboBox;
    @FXML private ComboBox<Genre> genreComboBox;
    @FXML private ComboBox<Mood> moodComboBox;

    @FXML private CheckBox publicCheckBox;
    @FXML private Label selectedFileLabel;
    @FXML private Label statusLabel;

    @FXML private Button saveButton;
    @FXML private Button cancelEditButton;
    @FXML private Button deleteButton;

    private final ArtistService artistService =
            Factory.INSTANCE.getArtistService();

    private final AlbumService albumService =
            Factory.INSTANCE.getAlbumService();

    private final SongService songService =
            Factory.INSTANCE.getSongService();

    private final SongUploadService uploadService =
            Factory.INSTANCE.getSongUploadService();

    private User user;
    private File selectedMp3;
    private Song editingSong;
    private boolean changingSelection;

    @FXML
    private void initialize() {
        artistComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Artist artist, boolean empty) {
                super.updateItem(artist, empty);
                setText(empty || artist == null ? null : artist.getName());
            }
        });
        artistComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Artist artist, boolean empty) {
                super.updateItem(artist, empty);
                setText(empty || artist == null ? null : artist.getName());
            }
        });

        albumComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Album album, boolean empty) {
                super.updateItem(album, empty);
                setText(empty || album == null ? null : album.getTitle());
            }
        });
        albumComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Album album, boolean empty) {
                super.updateItem(album, empty);
                setText(empty || album == null ? null : album.getTitle());
            }
        });

        genreComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Genre genre, boolean empty) {
                super.updateItem(genre, empty);
                setText(empty || genre == null ? null : genre.getName());
            }
        });
        genreComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Genre genre, boolean empty) {
                super.updateItem(genre, empty);
                setText(empty || genre == null ? null : genre.getName());
            }
        });

        moodComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Mood mood, boolean empty) {
                super.updateItem(mood, empty);
                setText(empty || mood == null ? null : mood.getName());
            }
        });
        moodComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Mood mood, boolean empty) {
                super.updateItem(mood, empty);
                setText(empty || mood == null ? null : mood.getName());
            }
        });

        songListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Song song, boolean empty) {
                super.updateItem(song, empty);

                if (empty || song == null) {
                    setText(null);
                } else {
                    String visibility = song.isPublic()
                            ? UiText.text("visibility.public")
                            : UiText.text("visibility.private");
                    setText(song.getTitle() + "  [" + visibility + "]");
                }
            }
        });

        artistComboBox.valueProperty().addListener(
                (obs, oldArtist, newArtist) -> {
                    if (!changingSelection) {
                        editingSong = null;
                        loadAlbumsAndSongs(newArtist);
                        clearForm();
                    }
                });

        songListView.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldSong, newSong) -> {
                    if (newSong != null) {
                        showSongForEditing(newSong);
                    }
                });

        saveButton.setText(UiText.text("song.upload"));
        cancelEditButton.setDisable(true);
        deleteButton.setDisable(true);

        loadCatalogs();
    }

    public void setUser(User user) {
        this.user = user;
        loadArtists();
    }

    private void loadCatalogs() {
        try {
            genreComboBox.setItems(
                    FXCollections.observableArrayList(
                            songService.getGenres()));

            moodComboBox.setItems(
                    FXCollections.observableArrayList(
                            songService.getMoods()));
        } catch (RuntimeException e) {
            showError(UiText.text("error.operation"), e);
        }
    }

    private void loadArtists() {
        if (user == null || user.getId() == null) {
            return;
        }

        try {
            List<Artist> artists =
                    artistService.getManagedArtists(user.getId());

            artistComboBox.setItems(
                    FXCollections.observableArrayList(artists));

            if (!artists.isEmpty()) {
                artistComboBox.getSelectionModel().selectFirst();
            } else {
                songListView.getItems().clear();
                albumComboBox.getItems().clear();
                statusLabel.setText(
                        UiText.text("artist.empty"));
            }
        } catch (RuntimeException e) {
            showError(UiText.text("error.operation"), e);
        }
    }

    private void loadAlbumsAndSongs(Artist artist) {
        songListView.getItems().clear();
        albumComboBox.getItems().clear();

        if (artist == null || user == null || user.getId() == null) {
            return;
        }

        try {
            // Albums are loaded only for the selected artist.
            albumComboBox.setItems(
                    FXCollections.observableArrayList(
                            albumService.getArtistAlbums(artist.getId())));

            // This service method includes private local songs too.
            songListView.setItems(
                    FXCollections.observableArrayList(
                            songService.getManagedSongs(
                                    user.getId(), artist.getId())));

            statusLabel.setText(
                    UiText.text("song.count", songListView.getItems().size()));
        } catch (RuntimeException e) {
            showError(UiText.text("error.operation"), e);
        }
    }

    @FXML
    private void handleChooseMp3() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(UiText.text("song.chooseTitle"));

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        UiText.text("song.mp3Files"), "*.mp3", "*.MP3", "*.Mp3", "*.mP3"));

        Window window = titleField.getScene() == null
                ? null
                : titleField.getScene().getWindow();

        File file = chooser.showOpenDialog(window);

        // Cancelled selection: do not upload anything.
        if (file == null) {
            return;
        }

        selectedMp3 = file;
        selectedFileLabel.setText(file.getName());

        if (titleField.getText() == null
                || titleField.getText().isBlank()) {
            String name = file.getName();
            int dot = name.lastIndexOf('.');
            titleField.setText(dot > 0 ? name.substring(0, dot) : name);
        }
    }

    @FXML
    private void handleSave() {
        if (user == null || user.getId() == null) {
            showMessage(UiText.text("error.operation"), UiText.text("error.signIn"));
            return;
        }

        Artist artist = artistComboBox.getValue();

        if (artist == null) {
            showMessage(UiText.text("error.validation"), UiText.text("song.selectArtist"));
            return;
        }

        String title = titleField.getText();

        if (title == null || title.isBlank()) {
            showMessage(UiText.text("error.validation"), UiText.text("error.songTitle"));
            return;
        }

        Integer duration;
        try {
            duration = parseDuration(durationField.getText());
        } catch (IllegalArgumentException e) {
            showMessage(UiText.text("error.validation"), UiText.text("song.durationInvalid"));
            return;
        }

        Album album = albumComboBox.getValue();
        Genre genre = genreComboBox.getValue();
        Mood mood = moodComboBox.getValue();

        Long albumId = album == null ? null : album.getId();
        Long genreId = genre == null ? null : genre.getId();
        Long moodId = mood == null ? null : mood.getId();

        try {
            if (editingSong != null) {
                // Editing existing song metadata.
                songService.updateSong(
                        user.getId(),
                        editingSong.getId(),
                        title,
                        albumId,
                        genreId,
                        moodId,
                        coverUrlField.getText(),
                        publicCheckBox.isSelected());

                statusLabel.setText(UiText.text("song.updated"));
            } else {
                // A new song requires an MP3 file.
                if (selectedMp3 == null) {
                    showMessage(
                            UiText.text("error.validation"),
                            UiText.text("song.fileRequired"));
                    return;
                }

                uploadService.upload(
                        user.getId(),
                        artist.getId(),
                        selectedMp3.toPath(),
                        title,
                        albumId,
                        genreId,
                        moodId,
                        duration,
                        coverUrlField.getText(),
                        publicCheckBox.isSelected());

                statusLabel.setText(UiText.text("song.uploaded"));
            }

            loadAlbumsAndSongs(artist);
            clearForm();

        } catch (IOException | RuntimeException e) {
            showError(UiText.text("error.operation"), e);
        }
    }

    private Integer parseDuration(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            int seconds = Integer.parseInt(value.trim());

            if (seconds <= 0) {
                throw new IllegalArgumentException(
                        "Duration must be greater than zero.");
            }

            return seconds;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Duration must be entered in seconds.");
        }
    }

    private void showSongForEditing(Song song) {
        if (song == null) {
            return;
        }

        changingSelection = true;
        try {
            Artist artist = artistComboBox.getItems().stream()
                    .filter(a -> a.getId() == song.getArtistId())
                    .findFirst()
                    .orElse(null);

            if (artist != null
                    && artistComboBox.getValue() != artist) {
                artistComboBox.setValue(artist);
                loadAlbumsAndSongs(artist);
            }

            editingSong = song;

            titleField.setText(song.getTitle());
            coverUrlField.setText(song.getCoverUrl());

            durationField.setText(
                    song.getDurationSeconds() == null
                            ? ""
                            : song.getDurationSeconds().toString());

            publicCheckBox.setSelected(song.isPublic());

            selectAlbum(song.getAlbumId());
            selectGenre(song.getGenreId());
            selectMood(song.getMoodId());

            selectedMp3 = null;
            selectedFileLabel.setText(
                    UiText.text("song.keepFile"));

            saveButton.setText(UiText.text("song.save"));
            cancelEditButton.setDisable(false);
            deleteButton.setDisable(false);

        } finally {
            changingSelection = false;
        }
    }

    private void selectAlbum(Long id) {
        albumComboBox.getSelectionModel().clearSelection();

        if (id == null) return;

        albumComboBox.getItems().stream()
                .filter(a -> id.equals(a.getId()))
                .findFirst()
                .ifPresent(album -> albumComboBox.setValue(album));
    }

    private void selectGenre(Long id) {
        genreComboBox.getSelectionModel().clearSelection();

        if (id == null) return;

        genreComboBox.getItems().stream()
                .filter(g -> id.equals(g.getId()))
                .findFirst()
                .ifPresent(genre -> genreComboBox.setValue(genre));
    }

    private void selectMood(Long id) {
        moodComboBox.getSelectionModel().clearSelection();

        if (id == null) return;

        moodComboBox.getItems().stream()
                .filter(m -> id.equals(m.getId()))
                .findFirst()
                .ifPresent(mood -> moodComboBox.setValue(mood));
    }

    @FXML
    private void handleCancelEdit() {
        songListView.getSelectionModel().clearSelection();
        editingSong = null;
        clearForm();
    }

    @FXML
    private void handleDelete() {
        if (editingSong == null || user == null
                || user.getId() == null) {
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION);

        WindowFrame.style(confirmation);
        if (titleField.getScene() != null) confirmation.initOwner(titleField.getScene().getWindow());
        LanguageManager.localizeAlertButtons(confirmation);
        confirmation.setTitle(UiText.text("song.delete"));
        confirmation.setHeaderText(
                UiText.text("song.deleteConfirm", editingSong.getTitle()));
        confirmation.setContentText(
                UiText.text("state.irreversible"));

        ButtonType result = confirmation.showAndWait()
                .orElse(ButtonType.CANCEL);

        if (result.getButtonData() != ButtonBar.ButtonData.OK_DONE) {
            return;
        }

        Artist artist = artistComboBox.getValue();

        try {
            songService.deleteSong(
                    user.getId(), editingSong.getId());

            statusLabel.setText(UiText.text("song.deleted"));

            editingSong = null;
            loadAlbumsAndSongs(artist);
            clearForm();

        } catch (RuntimeException e) {
            showError(UiText.text("error.operation"), e);
        }
    }

    private void clearForm() {
        editingSong = null;
        selectedMp3 = null;

        titleField.clear();
        coverUrlField.clear();
        durationField.clear();

        albumComboBox.getSelectionModel().clearSelection();
        genreComboBox.getSelectionModel().clearSelection();
        moodComboBox.getSelectionModel().clearSelection();

        publicCheckBox.setSelected(true);
        selectedFileLabel.setText(UiText.text("song.noFile"));

        saveButton.setText(UiText.text("song.upload"));
        cancelEditButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private void showMessage(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        WindowFrame.style(alert);
        if (titleField.getScene() != null) alert.initOwner(titleField.getScene().getWindow());
        LanguageManager.localizeAlertButtons(alert);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String title, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        WindowFrame.style(alert);
        if (titleField.getScene() != null) alert.initOwner(titleField.getScene().getWindow());
        LanguageManager.localizeAlertButtons(alert);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(UiText.error(exception));
        java.util.logging.Logger.getLogger(SongManagementController.class.getName())
                .log(java.util.logging.Level.WARNING, title, exception);
        alert.showAndWait();
    }
}
