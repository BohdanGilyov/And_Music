package sk.upjs.ics.controller;

import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import sk.upjs.ics.model.AlbumMatch;
import java.util.concurrent.Callable;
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
import sk.upjs.ics.ui.WindowFrame;

import java.text.MessageFormat;
import java.util.ArrayList;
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
    private record FilterOptions(List<Genre> genres, List<Mood> moods) {}
    private Task<FilterOptions> filterLoad;
    private boolean updatingFilters;
    private String lastQuery = "";
    private Task<?> activeSearch;
    private final List<Task<?>> playlistTasks = new ArrayList<>();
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
        moodBox.setConverter(nameConverter(sk.upjs.ics.ui.UiText::moodName));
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
        genreBox.setDisable(true);
        moodBox.setDisable(true);
        resetFiltersButton.setDisable(true);
        filterStatusLabel.setText(filterText("loadingFilters"));
        Task<FilterOptions> task = new Task<>() {
            @Override protected FilterOptions call() {
                return new FilterOptions(Factory.INSTANCE.getGenreDAO().findAll(),
                        Factory.INSTANCE.getMoodDAO().findAll());
            }
        };
        filterLoad = task;
        task.setOnSucceeded(event -> {
            if (disposed || filterLoad != task) return;
            updatingFilters = true;
            try {
                genreBox.getItems().setAll(task.getValue().genres());
                moodBox.getItems().setAll(task.getValue().moods());
            } finally { updatingFilters = false; }
            genreBox.setDisable(false);
            moodBox.setDisable(false);
            resetFiltersButton.setDisable(false);
            filterStatusLabel.setText("");
            filterLoad = null;
        });
        task.setOnFailed(event -> {
            if (disposed || filterLoad != task) return;
            filterStatusLabel.setText(filterText("filtersFailed"));
            filterLoad = null;
        });
        start(task, "search-filters");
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
        cancelSearch();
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
        if (category != 0) {
            if (query.isEmpty()) {
                searchStatusLabel.setText(LanguageManager.text("search.collectionPrompt"));
                return;
            }
            if (category == 1) searchAlbums(query);
            else searchPlaylists(query);
            return;
        }
        if (query.isEmpty() && genre == null && mood == null) {
            searchStatusLabel.setText(filterText("prompt"));
            return;
        }
        loadResults(() -> Factory.INSTANCE.getSearchService().search(query, genre, mood), this::showTracks);
    }

    private void searchAlbums(String query) {
        loadResults(() -> Factory.INSTANCE.getAlbumService().searchCatalog(query), results -> {
            showCount(results.albums().size(), results.offline());
            for (AlbumMatch album : results.albums()) {
                addCollection(album.title() + " · " + album.artist(), () -> {
                    openDetail(album.title());
                    loadResults(() -> Factory.INSTANCE.getAlbumService().tracks(album), this::showTracks);
                });
            }
        });
    }

    private void searchPlaylists(String query) {
        long userId = user.getId();
        var service = Factory.INSTANCE.getPlaylistService();
        loadResults(() -> service.searchOtherPublicPlaylists(userId, query), playlists -> {
            showCount(playlists.size(), false);
            for (Playlist playlist : playlists) {
                addCollection(playlist.getName() + " · #" + playlist.getUserId(), () -> {
                    openDetail(playlist.getName());
                    loadResults(() -> Factory.INSTANCE.getSearchService().describeAll(
                                    service.getPlaylistSongs(userId, playlist.getId())),
                            tracks -> showTracks(new SearchService.Results(tracks, false), true));
                });
            }
        });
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

    private void showTracks(SearchService.Results results) { showTracks(results, false); }

    private void showTracks(SearchService.Results results, boolean playlist) {
        searchStatusLabel.setText((results.tracks().isEmpty() ? filterText("empty") :
                filterText("found", results.tracks().size()))
                + (results.jamendoUnavailable() ? " " + filterText("localOnly") : ""));
        List<SearchResult> tracks = List.copyOf(results.tracks());
        tracks.forEach(track -> searchResultsContainer.getChildren().add(createTrackRow(track,
                playlist ? () -> onPlaylistPlay.accept(track, tracks) : () -> onPlay.accept(track))));
    }

    private <T> void loadResults(Callable<T> query, Consumer<T> render) {
        cancelSearch();
        searchStatusLabel.setText(filterText("searching"));
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return query.call(); }
        };
        activeSearch = task;
        task.setOnSucceeded(event -> {
            if (disposed || activeSearch != task) return;
            activeSearch = null;
            render.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            if (disposed || activeSearch != task) return;
            searchStatusLabel.setText(filterText("searchFailed", message(task.getException())));
            activeSearch = null;
        });
        start(task, "music-search");
    }

    private HBox createTrackRow(SearchResult track, Runnable playAction) {
        Label title = new Label(display(track.title(), sk.upjs.ics.ui.MusicUpdateText.text("search.untitled")));
        title.setStyle("-fx-text-fill: -music-text; -fx-font-size: 14px; -fx-font-weight: bold;");
        title.setWrapText(true);
        String detail = display(track.artist(), sk.upjs.ics.ui.MusicUpdateText.text("search.unknownArtist"));
        if (track.album() != null && !track.album().isBlank()) detail += " | " + track.album();
        detail += track.songId() == null ? " | Jamendo" : " | " + sk.upjs.ics.ui.UiText.text("search.saved");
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
        add.setOnAction(event -> choosePlaylist(track, add));
        HBox row = new HBox(12, info, duration, add, play);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle("-fx-background-color: -music-surface; -fx-background-radius: 10; -fx-border-color: -music-border; -fx-border-radius: 10;");
        return row;
    }

    private void choosePlaylist(SearchResult track, Button button) {
        if (user == null || user.getId() == null) { searchStatusLabel.setText(sk.upjs.ics.ui.UiText.text("error.signIn")); return; }
        long userId = user.getId();
        button.setDisable(true);
        searchStatusLabel.setText(sk.upjs.ics.ui.UiText.text("state.loading"));
        Task<List<Playlist>> task = new Task<>() {
            @Override protected List<Playlist> call() {
                return Factory.INSTANCE.getPlaylistService().getUserPlaylists(userId);
            }
        };
        playlistTasks.add(task);
        task.setOnSucceeded(event -> {
            playlistTasks.remove(task);
            if (disposed) return;
            button.setDisable(false);
            List<Playlist> playlists = task.getValue();
            if (playlists.isEmpty()) { searchStatusLabel.setText(sk.upjs.ics.ui.MusicUpdateText.text("playlist.createFirst")); return; }
            Dialog<Playlist> dialog = new Dialog<>();
            WindowFrame.style(dialog);
            dialog.initOwner(searchResultsContainer.getScene().getWindow());
            dialog.setTitle(LanguageManager.text("search.add"));
            dialog.setHeaderText(sk.upjs.ics.ui.MusicUpdateText.text("playlist.choose") + ": " + track.title());
            ButtonType addType = new ButtonType(LanguageManager.text("search.add"), ButtonBar.ButtonData.OK_DONE);
            ButtonType cancel = new ButtonType(LanguageManager.text("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(addType, cancel);
            ListView<Playlist> list = new ListView<>(FXCollections.observableArrayList(playlists));
            list.setPrefHeight(Math.min(320, Math.max(100, playlists.size() * 42.0)));
            dialog.getDialogPane().lookupButton(addType).disableProperty()
                    .bind(list.getSelectionModel().selectedItemProperty().isNull());
            list.setCellFactory(view -> new ListCell<>() {
                @Override protected void updateItem(Playlist item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getName() + (item.isPublic() ? " | " + LanguageManager.text("search.public") : ""));
                }
            });
            list.getSelectionModel().selectFirst();
            dialog.getDialogPane().setContent(list);
            dialog.setResultConverter(type -> type == addType ? list.getSelectionModel().getSelectedItem() : null);
            dialog.showAndWait().ifPresent(playlist -> { if (!disposed) saveTrack(track, playlist, userId, button); });
        });
        task.setOnFailed(event -> failed(task, button));
        start(task, "load-playlists");
    }

    private void saveTrack(SearchResult track, Playlist playlist, long userId, Button button) {
        button.setDisable(true);
        searchStatusLabel.setText(sk.upjs.ics.ui.UiText.text("search.adding"));
        Task<Void> task = new Task<>() {
            @Override protected Void call() throws Exception {
                long songId = Factory.INSTANCE.getPlaybackService().resolveSong(userId, track).getId();
                Factory.INSTANCE.getPlaylistService().addSong(userId, playlist.getId(), songId);
                return null;
            }
        };
        playlistTasks.add(task);
        task.setOnSucceeded(event -> {
            playlistTasks.remove(task);
            if (disposed) return;
            button.setDisable(false);
            button.setText(sk.upjs.ics.ui.MusicUpdateText.text("search.added"));
            searchStatusLabel.setText(sk.upjs.ics.ui.UiText.text("search.addedTo", playlist.getName()));
        });
        task.setOnFailed(event -> failed(task, button));
        start(task, "add-to-playlist");
    }

    private void failed(Task<?> task, Button button) {
        playlistTasks.remove(task);
        if (disposed) return;
        button.setDisable(false);
        searchStatusLabel.setText(sk.upjs.ics.ui.UiText.text("search.playlistFailed"));
    }
    private void cancelSearch() {
        if (activeSearch != null) activeSearch.cancel();
        activeSearch = null;
    }
    public void dispose() {
        disposed = true;
        cancelSearch();
        if (filterLoad != null) filterLoad.cancel();
        filterLoad = null;
        for (Task<?> task : new ArrayList<>(playlistTasks)) task.cancel();
        playlistTasks.clear();
    }
    private void start(Task<?> task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }
    private String message(Throwable error) { return sk.upjs.ics.ui.UiText.error(error); }
    private String display(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
}
