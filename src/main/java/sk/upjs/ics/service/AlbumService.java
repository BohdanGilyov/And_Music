package sk.upjs.ics.service;

import sk.upjs.ics.DAO.AlbumDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Album;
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
