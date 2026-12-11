package sk.upjs.ics.service;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.*;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SearchService {
    private final SongDAO songs;
    private final ArtistDAO artists;
    private final AlbumDAO albums;
    private final JamendoDAO jamendo;

    public SearchService(SongDAO songs, ArtistDAO artists, AlbumDAO albums, JamendoDAO jamendo) {
        this.songs = songs;
        this.artists = artists;
        this.albums = albums;
        this.jamendo = jamendo;
    }

    public record Results(List<SearchResult> tracks, boolean jamendoUnavailable) {
        public Results {
            tracks = List.copyOf(tracks);
        }
    }

    public Results search(String query) throws InterruptedException {
        if (query == null || query.isBlank()) return new Results(List.of(), false);
        String text = query.trim();
        if (text.equalsIgnoreCase("meow")) {
            showEasterEgg();
            return new Results(List.of(), false);
        }

        List<SearchResult> result = new ArrayList<>();
        Set<Long> externalIds = new HashSet<>();
        for (Song song : songs.search(text)) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            // DAO searches public songs by title, artist and album.
            if (song.getJamendoId() != null && !externalIds.add(song.getJamendoId())) continue;
            result.add(describe(song));
        }
        try {
            for (JamendoTrack track : jamendo.search(text)) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                if (track.id() > 0 && externalIds.add(track.id())) {
                    result.add(SearchResult.remote(track));
                }
            }
            return new Results(result, false);
        } catch (IOException | IllegalStateException e) {
            // Local results remain usable if the network or Jamendo configuration fails.
            return new Results(result, true);
        }
    }

    private void showEasterEgg() {
        URL resource = SearchService.class.getResource("/sk/upjs/ics/easterEgg.jpg");
        if (resource == null) {
            throw new IllegalStateException("Resource easterEgg.jpg was not found");
        }

        Image image = new Image(resource.toExternalForm());
        if (image.isError()) {
            throw new IllegalStateException("Could not load easterEgg.jpg", image.getException());
        }

        Platform.runLater(() -> {
            ImageView imageView = new ImageView(image);
            imageView.setPreserveRatio(true);
            imageView.setFitWidth(600);
            imageView.setFitHeight(400);

            Stage stage = new Stage();
            stage.setTitle("Easter egg");
            stage.setScene(new Scene(new StackPane(imageView)));
            stage.sizeToScene();
            stage.show();
        });
    }

    public SearchResult describe(Song song) {
        Artist artist = artists.findById(song.getArtistId());
        Album album = song.getAlbumId() == null ? null : albums.findById(song.getAlbumId());
        return SearchResult.local(song, artist == null ? "Unknown artist" : artist.getName(),
                album == null ? null : album.getTitle());
    }
}
