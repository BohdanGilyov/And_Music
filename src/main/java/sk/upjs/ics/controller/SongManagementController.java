package sk.upjs.ics.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.*;
import sk.upjs.ics.service.*;
import sk.upjs.ics.ui.ThemeManager;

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
                            ? "Public"
                            : "Private";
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

        saveButton.setText("Upload song");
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
            showError("Could not load genres and moods", e);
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
                        "You do not manage any artists yet.");
            }
        } catch (RuntimeException e) {
            showError("Could not load artists", e);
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
                    "Songs loaded: " + songListView.getItems().size());
        } catch (RuntimeException e) {
            showError("Could not load songs", e);
        }
    }

    @FXML
    private void handleChooseMp3() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose an MP3 file");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "MP3 audio files", "*.mp3"));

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
            showMessage("Error", "User is not available.");
            return;
        }

        Artist artist = artistComboBox.getValue();

        if (artist == null) {
            showMessage("Validation", "Select an artist first.");
            return;
        }

        String title = titleField.getText();

        if (title == null || title.isBlank()) {
            showMessage("Validation", "Enter the song title.");
            return;
        }

        Integer duration;
        try {
            duration = parseDuration(durationField.getText());
        } catch (IllegalArgumentException e) {
            showMessage("Validation", e.getMessage());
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

                statusLabel.setText("Song updated.");
            } else {
                // A new song requires an MP3 file.
                if (selectedMp3 == null) {
                    showMessage(
                            "Validation",
                            "Choose an MP3 file before uploading.");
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

                statusLabel.setText("Song uploaded successfully.");
            }

            loadAlbumsAndSongs(artist);
            clearForm();

        } catch (IOException | RuntimeException e) {
            showError("Could not save song", e);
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
                    "Existing audio file will be kept.");

            saveButton.setText("Save changes");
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

        ThemeManager.apply(confirmation.getDialogPane());
        confirmation.setTitle("Delete song");
        confirmation.setHeaderText(
                "Delete \"" + editingSong.getTitle() + "\"?");
        confirmation.setContentText(
                "This action cannot be undone.");

        ButtonType result = confirmation.showAndWait()
                .orElse(ButtonType.CANCEL);

        if (result != ButtonType.OK) {
            return;
        }

        Artist artist = artistComboBox.getValue();

        try {
            songService.deleteSong(
                    user.getId(), editingSong.getId());

            statusLabel.setText("Song deleted.");

            editingSong = null;
            loadAlbumsAndSongs(artist);
            clearForm();

        } catch (RuntimeException e) {
            showError("Could not delete song", e);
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
        selectedFileLabel.setText("No file selected.");

        saveButton.setText("Upload song");
        cancelEditButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private void showMessage(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        ThemeManager.apply(alert.getDialogPane());
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String title, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        ThemeManager.apply(alert.getDialogPane());
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(
                exception.getMessage() == null
                        ? "An unexpected error occurred."
                        : exception.getMessage());
        alert.showAndWait();
    }
}
