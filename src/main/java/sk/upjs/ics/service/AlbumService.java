package sk.upjs.ics.service;

import sk.upjs.ics.DAO.AlbumDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Album;
import sk.upjs.ics.model.AlbumMatch;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.Song;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.time.LocalDate;
import java.util.List;

public class AlbumService {
    private final AlbumDAO albumDAO = Factory.INSTANCE.getAlbumDAO();
    private final ArtistService artistService = Factory.INSTANCE.getArtistService();

    public Album getAlbumById(long id) { return albumDAO.findById(id); }
    public List<Album> getAllAlbums() { return albumDAO.findAll(); }
    public List<Album> getArtistAlbums(long artistId) { return albumDAO.findByArtistId(artistId); }
    public List<Album> searchAlbums(String title) {
        return title == null || title.isBlank() ? List.of() : albumDAO.findByTitle(title.trim());
    }
    public record Matches(List<AlbumMatch> albums, boolean offline) {}

    public Matches searchCatalog(String title) throws InterruptedException {
        List<AlbumMatch> matches = new ArrayList<>();
        var externalIds = new HashSet<Long>();
        for (Album album : searchAlbums(title)) {
            var artist = artistService.getArtistById(album.getArtistId());
            matches.add(new AlbumMatch(album.getId(), album.getJamendoId(), album.getTitle(),
                    artist == null ? "" : artist.getName()));
            if (album.getJamendoId() != null) externalIds.add(album.getJamendoId());
        }
        try {
            for (var remote : Factory.INSTANCE.getJamendoClient().searchAlbums(title)) {
                if (externalIds.add(remote.jamendoId())) matches.add(remote);
            }
            return new Matches(matches, false);
        } catch (IOException | IllegalStateException unavailable) {
            return new Matches(matches, true);
        }
    }

    public SearchService.Results tracks(AlbumMatch album) throws InterruptedException {
        var songs = Factory.INSTANCE.getSongDAO();
        var search = Factory.INSTANCE.getSearchService();
        var tracks = new ArrayList<SearchResult>();
        var externalIds = new HashSet<Long>();
        if (album.localId() != null) {
            for (Song song : songs.findPublicByAlbumId(album.localId())) {
                tracks.add(search.describe(song));
                if (song.getJamendoId() != null) externalIds.add(song.getJamendoId());
            }
        }
        if (album.jamendoId() == null) return new SearchService.Results(tracks, false);
        try {
            for (var remote : Factory.INSTANCE.getJamendoClient().albumTracks(album.jamendoId())) {
                if (!externalIds.add(remote.id())) continue;
                Song saved = songs.findByJamendoId(remote.id());
                if (saved == null) tracks.add(SearchResult.remote(remote));
                else if (saved.isPublic()) tracks.add(search.describe(saved));
            }
            return new SearchService.Results(tracks, false);
        } catch (IOException | IllegalStateException unavailable) {
            return new SearchService.Results(tracks, true);
        }
    }

    public Album createAlbum(long userId, long artistId, String title, LocalDate releaseDate, String coverUrl) {
        artistService.requireManagedArtist(userId, artistId);
        Album album = new Album();
        album.setArtistId(artistId);
        album.setTitle(validateTitle(title));
        album.setReleaseDate(releaseDate);
        album.setCoverUrl(coverUrl);
        albumDAO.create(album);
        return album;
    }
    public Album updateAlbum(long userId, long albumId, String title, LocalDate releaseDate, String coverUrl) {
        Album album = requireManagedAlbum(userId, albumId);
        album.setTitle(validateTitle(title));
        album.setReleaseDate(releaseDate);
        album.setCoverUrl(coverUrl);
        albumDAO.update(album);
        return album;
    }
    public void deleteAlbum(long userId, long albumId) {
        requireManagedAlbum(userId, albumId);
        albumDAO.delete(albumId);
    }
    private Album requireManagedAlbum(long userId, long albumId) {
        Album album = albumDAO.findById(albumId);
        if (album == null) throw new IllegalArgumentException("Album not found.");
        artistService.requireManagedArtist(userId, album.getArtistId());
        return album;
    }
    private String validateTitle(String title) {
        if (title == null || title.isBlank() || title.trim().length() > 255) {
            throw new IllegalArgumentException("Invalid album title.");
        }
        return title.trim();
    }
}
