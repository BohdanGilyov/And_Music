package sk.upjs.ics.service;

import sk.upjs.ics.DAO.*;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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
        return search(query, null, null);
    }

    public Results search(String query, Genre genre, Mood mood) throws InterruptedException {
        String text = query == null ? "" : query.trim();
        boolean filtered = genre != null || mood != null;
        if (text.isEmpty() && !filtered) return new Results(List.of(), false);
        List<SearchResult> result = new ArrayList<>();
        Set<Long> externalIds = new HashSet<>();
        List<Song> local = text.isEmpty() ? songs.findAllPublic() : songs.search(text);
        for (Song song : local) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if (!song.isPublic() || !matches(song, genre, mood, false)) continue;
            if (song.getJamendoId() != null && !externalIds.add(song.getJamendoId())) continue;
            result.add(describe(song));
        }
        List<String> tags = new ArrayList<>();
        if (genre != null) tags.add(toTag(genre.getName()));
        if (mood != null) tags.add(toTag(mood.getName()));
        try {
            List<JamendoTrack> remote = filtered ? jamendo.search(text, tags) : jamendo.search(text);
            for (JamendoTrack track : remote) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                if (track.id() <= 0 || !externalIds.add(track.id())) continue;
                if (filtered) {
                    // A saved Jamendo track can have missing local genre/mood metadata.
                    // Use the remote tag match only for missing fields, never for a
                    // conflicting known field or a private local track.
                    Song saved = songs.findByJamendoId(track.id());
                    if (saved != null) {
                        if (saved.isPublic() && matches(saved, genre, mood, true)) {
                            result.add(describe(saved));
                        }
                        continue;
                    }
                }
                result.add(SearchResult.remote(track));
            }
            return new Results(result, false);
        } catch (IOException | IllegalStateException e) {
            return new Results(result, true);
        }
    }

    private boolean matches(Song song, Genre genre, Mood mood, boolean allowMissing) {
        return (genre == null || Objects.equals(genre.getId(), song.getGenreId())
                || (allowMissing && song.getGenreId() == null))
                && (mood == null || Objects.equals(mood.getId(), song.getMoodId())
                || (allowMissing && song.getMoodId() == null));
    }

    private String toTag(String name) {
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "hip hop" -> "hiphop";
            case "r&b" -> "rnb";
            default -> normalized.replace(" ", "");
        };
    }

    public SearchResult describe(Song song) {
        Artist artist = artists.findById(song.getArtistId());
        Album album = song.getAlbumId() == null ? null : albums.findById(song.getAlbumId());
        return SearchResult.local(song, artist == null ? "Unknown artist" : artist.getName(),
                album == null ? null : album.getTitle(), album == null ? null : album.getCoverUrl());
    }
}
