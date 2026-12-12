package sk.upjs.ics.service;

import sk.upjs.ics.DAO.*;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
        var local = songs.searchWithDetails(text, genre == null ? null : genre.getId(),
                mood == null ? null : mood.getId());
        for (SongDAO.Details row : local) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if (row.song().getJamendoId() != null) externalIds.add(row.song().getJamendoId());
            result.add(describe(row));
        }
        List<String> tags = new ArrayList<>();
        if (genre != null) tags.add(toTag(genre.getName()));
        if (mood != null) tags.add(toTag(mood.getName()));
        try {
            List<JamendoTrack> remote = filtered ? jamendo.search(text, tags) : jamendo.search(text);
            appendRemote(result, externalIds, remote, genre, mood);
            return new Results(result, false);
        } catch (IOException | IllegalStateException e) {
            return new Results(result, true);
        }
    }

    // Resolve the entire page at once, including private records that must be hidden.
    void appendRemote(List<SearchResult> result, Set<Long> externalIds, List<JamendoTrack> remote,
                      Genre genre, Mood mood) throws InterruptedException {
        List<Long> ids = remote.stream().map(JamendoTrack::id)
                .filter(id -> id > 0 && !externalIds.contains(id)).distinct().toList();
        Map<Long, SongDAO.Details> saved = new HashMap<>();
        for (var row : songs.findDetailsByJamendoIds(ids)) saved.put(row.song().getJamendoId(), row);
        for (JamendoTrack track : remote) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if (track.id() <= 0 || !externalIds.add(track.id())) continue;
            var row = saved.get(track.id());
            if (row == null) {
                result.add(SearchResult.remote(track));
                continue;
            }
            Song song = row.song();
            // Remote tags may fill missing metadata but cannot override a known conflict.
            if (!song.isPublic()) continue;
            if (genre != null && song.getGenreId() != null && !genre.getId().equals(song.getGenreId())) continue;
            if (mood != null && song.getMoodId() != null && !mood.getId().equals(song.getMoodId())) continue;
            result.add(describe(row));
        }
    }

    private SearchResult describe(SongDAO.Details row) {
        return SearchResult.local(row.song(), row.artist(), row.album(), row.albumCover());
    }

    /** Fetch display fields in bulk and keep the order of the already authorized selection. */
    public List<SearchResult> describeAll(List<Song> selection) {
        Map<Long, SearchResult> rows = new HashMap<>();
        var ids = selection.stream().map(Song::getId).distinct().toList();
        for (var row : songs.findDetailsByIds(ids)) rows.put(row.song().getId(), describe(row));
        return selection.stream().map(song -> rows.get(song.getId())).filter(Objects::nonNull).toList();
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
