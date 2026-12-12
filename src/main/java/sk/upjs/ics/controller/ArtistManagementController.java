package sk.upjs.ics.controller;

import sk.upjs.ics.ui.UiText;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Screen;
import java.io.IOException;
import sk.upjs.ics.ui.WindowFrame;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Album;
import sk.upjs.ics.model.Artist;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.AlbumService;
import sk.upjs.ics.service.ArtistService;
import sk.upjs.ics.ui.LanguageManager;

import java.time.LocalDate;
import java.util.List;

public class ArtistManagementController {
    @FXML private ListView<Artist> artistListView;
    @FXML private TextField newArtistNameField;
    @FXML private TextArea newArtistDescriptionArea;
    @FXML private Button deleteArtistButton;
    @FXML private Button saveArtistButton;
    @FXML private TextField managerIdField;
    @FXML private Button addManagerButton;
    @FXML private ListView<Album> albumListView;
    @FXML private TextField albumTitleField;
    @FXML private TextField releaseDateField;
    @FXML private TextField coverUrlField;
    @FXML private Button saveAlbumButton;
    @FXML private Button deleteAlbumButton;
    @FXML private Label statusLabel;
    @FXML private Label artistFormTitle;
    @FXML private Button createArtistButton;
    @FXML private Button cancelEditArtistButton;

    private User user;
    private final ArtistService artistService = Factory.INSTANCE.getArtistService();
    private final AlbumService albumService = Factory.INSTANCE.getAlbumService();

    @FXML
    private void initialize() {
        artistListView.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Artist artist, boolean empty) {
                super.updateItem(artist, empty);
                setText(empty || artist == null ? null : artist.getName());
            }
        });
        albumListView.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Album album, boolean empty) {
                super.updateItem(album, empty);
                setText(empty || album == null ? null : album.getTitle());
            }
        });
        artistListView.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldArtist, artist) -> showArtist(artist));
        albumListView.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldAlbum, album) -> showAlbum(album));
        deleteArtistButton.visibleProperty().bind(saveArtistButton.visibleProperty());
        deleteArtistButton.managedProperty().bind(deleteArtistButton.visibleProperty());
        showCreateForm();
    }

    public void setUser(User user) {
        this.user = user;
        loadArtists(null);
    }

    private void loadArtists(Long selectedId) {
        if (user == null || user.getId() == null) return;
        long userId = user.getId();
        try {
            List<Artist> artists = artistService.getManagedArtists(userId);
            artistListView.getSelectionModel().clearSelection();
            artistListView.setItems(FXCollections.observableArrayList(artists));
            if (artists.isEmpty()) clearArtistAndAlbums();
            else artistListView.getSelectionModel().select(artists.stream()
                    .filter(item -> item.getId().equals(selectedId)).findFirst().orElse(artists.getFirst()));
        } catch (RuntimeException error) {
            statusLabel.setText(UiText.error(error));
        }
    }

    private void showArtist(Artist artist) {
        if (artist == null) { clearArtistAndAlbums(); return; }
        // Only managed artists are listed. The service rechecks permissions on each change.
        boolean canManage = user.getRole() != User.Role.LISTENER;
        newArtistNameField.setText(artist.getName());
        newArtistDescriptionArea.setText(artist.getDescription());
        newArtistNameField.setDisable(!canManage);
        newArtistDescriptionArea.setDisable(!canManage);
        artistFormTitle.setText(LanguageManager.text("artist.profile"));
        createArtistButton.setVisible(false);
        createArtistButton.setManaged(false);
        saveArtistButton.setVisible(canManage);
        saveArtistButton.setManaged(canManage);
        cancelEditArtistButton.setVisible(canManage);
        cancelEditArtistButton.setManaged(canManage);
        saveArtistButton.setDisable(!canManage);
        managerIdField.setDisable(!canManage);
        addManagerButton.setDisable(!canManage);
        saveAlbumButton.setDisable(!canManage);
        deleteAlbumButton.setDisable(!canManage);
        albumTitleField.setDisable(!canManage);
        releaseDateField.setDisable(!canManage);
        coverUrlField.setDisable(!canManage);
        loadAlbums(artist);
    }

    private void clearArtistAndAlbums() {
        showCreateForm();
        albumListView.setItems(FXCollections.observableArrayList());
        clearAlbumFields();
    }

    private void showCreateForm() {
        newArtistNameField.clear();
        newArtistDescriptionArea.clear();
        newArtistNameField.setDisable(false);
        newArtistDescriptionArea.setDisable(false);
        artistFormTitle.setText(LanguageManager.text("artist.create"));
        createArtistButton.setVisible(true);
        createArtistButton.setManaged(true);
        saveArtistButton.setVisible(false);
        saveArtistButton.setManaged(false);
        cancelEditArtistButton.setVisible(false);
        cancelEditArtistButton.setManaged(false);
    }

    private void loadAlbums(Artist artist) {
        albumListView.getItems().clear();
        clearAlbumFields();
        try {
            albumListView.getItems().setAll(albumService.getArtistAlbums(artist.getId()));
        } catch (RuntimeException error) {
            statusLabel.setText(UiText.error(error));
        }
    }

    private void showAlbum(Album album) {
        if (album == null) { clearAlbumFields(); return; }
        albumTitleField.setText(album.getTitle());
        releaseDateField.setText(album.getReleaseDate() == null ? "" : album.getReleaseDate().toString());
        coverUrlField.setText(album.getCoverUrl());
    }

    private void clearAlbumFields() {
        albumListView.getSelectionModel().clearSelection();
        albumTitleField.clear(); releaseDateField.clear(); coverUrlField.clear();
    }

    @FXML private void handleCreateArtist() { saveArtist(null); }

    @FXML private void handleSaveArtist() {
        Artist selected = artistListView.getSelectionModel().getSelectedItem();
        if (selected != null) saveArtist(selected);
    }

    private void saveArtist(Artist selected) {
        long userId = user.getId();
        String name = newArtistNameField.getText();
        String description = newArtistDescriptionArea.getText();
        try {
            Artist saved = selected == null
                    ? artistService.createArtist(userId, name, description)
                    : artistService.updateArtist(userId, selected.getId(), name, description);
            statusLabel.setText(UiText.text(selected == null ? "artist.created" : "artist.saved"));
            loadArtists(saved.getId());
        } catch (RuntimeException error) {
            statusLabel.setText(UiText.error(error));
        }
    }

    @FXML private void handleDeleteArtist() {
        Artist artist = artistListView.getSelectionModel().getSelectedItem();
        if (artist == null) return;
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        WindowFrame.style(dialog);
        LanguageManager.localizeAlertButtons(dialog);
        dialog.initOwner(artistListView.getScene().getWindow());
        dialog.setHeaderText(LanguageManager.text("artist.confirmDelete", artist.getName()));
        dialog.setContentText(LanguageManager.text("artist.deleteWarning"));
        if (dialog.showAndWait().map(ButtonType::getButtonData).orElse(ButtonBar.ButtonData.CANCEL_CLOSE)
                != ButtonBar.ButtonData.OK_DONE) return;
        long userId = user.getId();
        try {
            artistService.deleteArtist(userId, artist.getId());
            statusLabel.setText(LanguageManager.text("artist.deleted"));
            loadArtists(null);
        } catch (RuntimeException error) {
            statusLabel.setText(UiText.error(error));
        }
    }

    @FXML private void handleAddManager() {
        Artist selected = artistListView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        try {
            long managerId = Long.parseLong(managerIdField.getText().trim());
            artistService.addManager(user.getId(), selected.getId(), managerId);
            managerIdField.clear();
            statusLabel.setText(UiText.text("artist.managerAdded"));
        } catch (NumberFormatException error) {
            statusLabel.setText(UiText.text("artist.invalidManager"));
        } catch (RuntimeException error) {
            statusLabel.setText(UiText.error(error));
        }
    }

    @FXML private void handleSaveAlbum() {
        Artist artist = artistListView.getSelectionModel().getSelectedItem();
        if (artist == null) return;
        LocalDate date;
        try {
            date = parseDate(releaseDateField.getText());
        } catch (java.time.format.DateTimeParseException invalid) {
            statusLabel.setText(LanguageManager.text("album.releaseDate"));
            return;
        }
        long userId = user.getId();
        Album selected = albumListView.getSelectionModel().getSelectedItem();
        String title = albumTitleField.getText();
        String cover = coverUrlField.getText();
        try {
            if (selected == null) albumService.createAlbum(userId, artist.getId(), title, date, cover);
            else albumService.updateAlbum(userId, selected.getId(), title, date, cover);
            statusLabel.setText(UiText.text(selected == null ? "album.created" : "album.saved"));
            loadAlbums(artist);
        } catch (RuntimeException error) {
            statusLabel.setText(UiText.error(error));
        }
    }

    @FXML private void handleDeleteAlbum() {
        Album selected = albumListView.getSelectionModel().getSelectedItem();
        Artist artist = artistListView.getSelectionModel().getSelectedItem();
        if (selected == null || artist == null) return;
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        WindowFrame.style(dialog);
        LanguageManager.localizeAlertButtons(dialog);
        dialog.initOwner(albumListView.getScene().getWindow());
        dialog.setTitle(LanguageManager.text("album.delete"));
        dialog.setHeaderText(LanguageManager.text("album.confirmDelete", selected.getTitle()));
        dialog.setContentText(LanguageManager.text("album.deleteWarning"));
        if (dialog.showAndWait().map(ButtonType::getButtonData).orElse(ButtonBar.ButtonData.CANCEL_CLOSE)
                != ButtonBar.ButtonData.OK_DONE) return;
        long userId = user.getId();
        try {
            albumService.deleteAlbum(userId, selected.getId());
            statusLabel.setText(UiText.text("album.deleted"));
            loadAlbums(artist);
        } catch (RuntimeException error) {
            statusLabel.setText(UiText.error(error));
        }
    }

    private LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) return null;
        return LocalDate.parse(text.trim());
    }

    @FXML
    private void handleCancelEditArtist() {
        artistListView.getSelectionModel().clearSelection();
        showCreateForm();
    }


    @FXML
    private void handleOpenSongManagement() {
        if (user == null || user.getId() == null) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/sk/upjs/ics/SongManagement.fxml"));

            loader.setResources(sk.upjs.ics.ui.UiText.bundle());

            Parent view = loader.load();

            SongManagementController controller = loader.getController();
            controller.setUser(user);

            Stage stage = new Stage(WindowFrame.stageStyle());
            stage.setTitle(sk.upjs.ics.ui.UiText.text("song.manage") + " - &Music");
            stage.initOwner(artistListView.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setScene(WindowFrame.scene(stage, view));
            // Fit the initial window to the monitor containing the artist window.
            var owner = stage.getOwner();
            var screen = Screen.getScreensForRectangle(owner.getX() + owner.getWidth() / 2,
                    owner.getY() + owner.getHeight() / 2, 1, 1).stream()
                    .findFirst().orElse(Screen.getPrimary()).getVisualBounds();
            double width = Math.min(900, screen.getWidth() * 0.94);
            double height = Math.min(860, screen.getHeight() * 0.90);
            stage.setWidth(width);
            stage.setHeight(height);
            stage.setX(screen.getMinX() + (screen.getWidth() - width) / 2);
            stage.setY(screen.getMinY() + (screen.getHeight() - height) / 2);
            stage.show();

        } catch (IOException | RuntimeException e) {
            statusLabel.setText(
                    sk.upjs.ics.ui.UiText.error(e));
        }
    }

}
