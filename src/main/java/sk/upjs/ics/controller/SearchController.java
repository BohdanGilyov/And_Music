package sk.upjs.ics.controller;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import sk.upjs.ics.model.AlbumMatch;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Genre;
import sk.upjs.ics.model.Mood;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.SearchService;
import sk.upjs.ics.ui.LanguageManager;
import sk.upjs.ics.ui.UiText;
import sk.upjs.ics.ui.MusicUpdateText;

import java.text.MessageFormat;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.function.Function;

public class SearchController {
    @FXML private ComboBox<String> categoryBox;
    @FXML private FlowPane trackFilters;
    @FXML private Button backButton;
    @FXML private Label queryLabel;
    @FXML private Label searchStatusLabel;
    @FXML private VBox searchResultsContainer;
    @FXML private ComboBox<Genre> genreBox;
    @FXML private ComboBox<Mood> moodBox;
    @FXML private Label genreLabel;
    @FXML private Label moodLabel;
    @FXML private Label filterStatusLabel;
    @FXML private Button resetFiltersButton;

    private final ResourceBundle filterTexts = LanguageManager.bundle("sk.upjs.ics.search_filters");
    private boolean updatingFilters;
    private String lastQuery = "";
    private Consumer<SearchResult> onPlay = track -> {};
    private java.util.function.BiConsumer<SearchResult, List<SearchResult>> onPlaylistPlay = (track, tracks) -> onPlay.accept(track);
    private User user;
    private boolean disposed;

    public void setUser(User user) { this.user = user; }
    public void setOnPlay(Consumer<SearchResult> onPlay) { this.onPlay = onPlay; }
    public void setOnPlaylistPlay(java.util.function.BiConsumer<SearchResult, List<SearchResult>> callback) {
        this.onPlaylistPlay = callback;
    }
    @FXML private void initialize() {
        updatingFilters = true;
        categoryBox.getItems().setAll(LanguageManager.text("playlist.songs"), LanguageManager.text("album.title"),
                LanguageManager.text("search.publicPlaylists"));
        categoryBox.getSelectionModel().selectFirst();
        categoryBox.valueProperty().addListener((obs, previous, category) -> handleFilterChanged());
        updatingFilters = false;
        genreLabel.setText(filterText("genre"));
        moodLabel.setText(filterText("mood"));
        genreBox.setPromptText(filterText("allGenres"));
        moodBox.setPromptText(filterText("allMoods"));
        resetFiltersButton.setText(filterText("reset"));
        genreBox.setConverter(nameConverter(Genre::getName));
        moodBox.setConverter(nameConverter(UiText::moodName));
        searchStatusLabel.setText(filterText("prompt"));
        loadFilters();
    }

    private <T> StringConverter<T> nameConverter(Function<T, String> name) {
        return new StringConverter<>() {
            @Override public String toString(T value) { return value == null ? "" : name.apply(value); }
            @Override public T fromString(String value) { return null; } // non-editable ComboBox
        };
    }

    private void loadFilters() {
        updatingFilters = true;
        try {
            var service = Factory.INSTANCE.getSongService();
            genreBox.getItems().setAll(service.getGenres());
            moodBox.getItems().setAll(service.getMoods());
            filterStatusLabel.setText("");
        } catch (RuntimeException error) {
            genreBox.setDisable(true);
            moodBox.setDisable(true);
            resetFiltersButton.setDisable(true);
            filterStatusLabel.setText(filterText("filtersFailed"));
        } finally {
            updatingFilters = false;
        }
    }

    @FXML private void handleFilterChanged() {
        if (!updatingFilters && !disposed) search(lastQuery);
    }

    @FXML private void handleResetFilters() {
        updatingFilters = true;
        try {
            genreBox.setValue(null);
            moodBox.setValue(null);
        } finally { updatingFilters = false; }
        search(lastQuery);
    }

    private String filterText(String key, Object... args) {
        String pattern = filterTexts.getString(key);
        return args.length == 0 ? pattern : new MessageFormat(pattern, filterTexts.getLocale()).format(args);
    }

    public void search(String rawQuery) {
        if (disposed) return;
        String query = rawQuery == null ? "" : rawQuery.trim();
        lastQuery = query;
        Genre genre = genreBox.getValue();
        Mood mood = moodBox.getValue();
        queryLabel.setText(query.isEmpty() ? filterText("title") : filterText("resultsFor", query));
        searchResultsContainer.getChildren().clear();
        backButton.setVisible(false);
        backButton.setManaged(false);
        int category = categoryBox.getSelectionModel().getSelectedIndex();
        trackFilters.setVisible(category == 0);
        trackFilters.setManaged(category == 0);
        filterStatusLabel.setVisible(category == 0);
        filterStatusLabel.setManaged(category == 0);
        if (query.isEmpty() && category != 0) {
            searchStatusLabel.setText(LanguageManager.text("search.collectionPrompt"));
            return;
        }
        if (query.isEmpty() && genre == null && mood == null) {
            searchStatusLabel.setText(filterText("prompt"));
            return;
        }

        try {
            switch (category) {
                case 1 -> searchAlbums(query);
                case 2 -> searchPlaylists(query);
                default -> showTracks(Factory.INSTANCE.getSearchService().search(query, genre, mood), false);
            }
        } catch (InterruptedException | RuntimeException error) {
            showSearchError(error);
        }
    }

    private void searchAlbums(String query) throws InterruptedException {
        var results = Factory.INSTANCE.getAlbumService().searchCatalog(query);
        showCount(results.albums().size(), results.offline());
        for (AlbumMatch album : results.albums()) {
            addCollection(album.title() + " · " + album.artist(), () -> openAlbum(album));
        }
    }

    private void openAlbum(AlbumMatch album) {
        openDetail(album.title());
        try {
            showTracks(Factory.INSTANCE.getAlbumService().tracks(album), false);
        } catch (InterruptedException | RuntimeException error) {
            showSearchError(error);
        }
    }

    private void searchPlaylists(String query) {
        var playlists = Factory.INSTANCE.getPlaylistService().searchOtherPublicPlaylists(user.getId(), query);
        showCount(playlists.size(), false);
        for (Playlist playlist : playlists) {
            addCollection(playlist.getName() + " · #" + playlist.getUserId(), () -> openPlaylist(playlist));
        }
    }

    private void openPlaylist(Playlist playlist) {
        openDetail(playlist.getName());
        try {
            var songs = Factory.INSTANCE.getPlaylistService().getPlaylistSongs(user.getId(), playlist.getId());
            var tracks = Factory.INSTANCE.getSearchService().describeAll(songs);
            showTracks(new SearchService.Results(tracks, false), true);
        } catch (RuntimeException error) {
            showSearchError(error);
        }
    }

    private void showSearchError(Exception error) {
        if (error instanceof InterruptedException) Thread.currentThread().interrupt();
        searchStatusLabel.setText(filterText("searchFailed", UiText.error(error)));
    }

    private void addCollection(String title, Runnable open) {
        Button button = new Button(title);
        button.getStyleClass().add("home-entry");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(e -> open.run());
        searchResultsContainer.getChildren().add(button);
    }

    private void openDetail(String title) {
        queryLabel.setText(title);
        searchResultsContainer.getChildren().clear();
        backButton.setManaged(true);
        backButton.setVisible(true);
    }

    @FXML private void handleBack() { search(lastQuery); }

    private void showCount(int count, boolean offline) {
        searchStatusLabel.setText(LanguageManager.text("search.matches", count)
                + (offline ? " " + filterText("localOnly") : ""));
    }

    private void showTracks(SearchService.Results results, boolean playlist) {
        searchStatusLabel.setText((results.tracks().isEmpty() ? filterText("empty") :
                filterText("found", results.tracks().size()))
                + (results.jamendoUnavailable() ? " " + filterText("localOnly") : ""));
        List<SearchResult> tracks = List.copyOf(results.tracks());
        tracks.forEach(track -> searchResultsContainer.getChildren().add(createTrackRow(track,
                playlist ? () -> onPlaylistPlay.accept(track, tracks) : () -> onPlay.accept(track))));
    }

    private HBox createTrackRow(SearchResult track, Runnable playAction) {
        Label title = new Label(display(track.title(), MusicUpdateText.text("search.untitled")));
        title.setStyle("-fx-text-fill: -music-text; -fx-font-size: 14px; -fx-font-weight: bold;");
        title.setWrapText(true);
        String detail = display(track.artist(), MusicUpdateText.text("search.unknownArtist"));
        if (track.album() != null && !track.album().isBlank()) detail += " | " + track.album();
        detail += track.songId() == null ? " | Jamendo" : " | " + UiText.text("search.saved");
        Label metadata = new Label(detail);
        metadata.setStyle("-fx-text-fill: -music-muted; -fx-font-size: 12px;");
        metadata.setWrapText(true);
        VBox info = new VBox(4, title, metadata);
        info.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(info, Priority.ALWAYS);
        Integer seconds = track.durationSeconds();
        Label duration = new Label(seconds == null ? "N/A" : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
        duration.setStyle("-fx-text-fill: -music-secondary;");
        Button play = new Button(LanguageManager.text("search.play"));
        play.setDisable(!track.playable());
        play.setStyle("-fx-background-color: -music-accent; -fx-text-fill: -music-on-accent; -fx-background-radius: 16;");
        play.setOnAction(event -> playAction.run());
        Button add = new Button(LanguageManager.text("search.add"));
        add.setStyle("-fx-background-color: -music-accent-soft; -fx-text-fill: -music-accent-text; -fx-background-radius: 16;");
        add.setOnAction(event -> addToPlaylist(track));
        HBox row = new HBox(12, info, duration, add, play);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle("-fx-background-color: -music-surface; -fx-background-radius: 10; -fx-border-color: -music-border; -fx-border-radius: 10;");
        return row;
    }

    private void addToPlaylist(SearchResult track) {
        if (user == null || user.getId() == null) {
            searchStatusLabel.setText(UiText.text("error.signIn"));
            return;
        }
        long userId = user.getId();
        try {
            var service = Factory.INSTANCE.getPlaylistService();
            List<Playlist> playlists = service.getUserPlaylists(userId);
            if (playlists.isEmpty()) {
                searchStatusLabel.setText(MusicUpdateText.text("playlist.createFirst"));
                return;
            }
            var choice = PlaylistController.choosePlaylist(
                    searchResultsContainer.getScene().getWindow(), track.title(), playlists);
            if (choice.isEmpty() || disposed) return;

            Playlist playlist = choice.get();
            long songId = Factory.INSTANCE.getPlaybackService().resolveSong(userId, track).getId();
            boolean added = service.addSong(userId, playlist.getId(), songId);
            searchStatusLabel.setText(added
                    ? UiText.text("search.addedTo", playlist.getName())
                    : LanguageManager.text("playlist.alreadyContains", playlist.getName()));
        } catch (SQLException | RuntimeException error) {
            searchStatusLabel.setText(UiText.text("search.playlistFailed"));
        }
    }

    public void dispose() {
        disposed = true;
    }

    private String display(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
}
