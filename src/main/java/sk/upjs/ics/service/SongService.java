package sk.upjs.ics.service;

import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.*;
import java.util.List;
import java.util.Objects;

public class SongService {
    private final SongDAO songDAO = Factory.INSTANCE.getSongDAO();
    private final AlbumDAO albumDAO = Factory.INSTANCE.getAlbumDAO();
    private final GenreDAO genreDAO = Factory.INSTANCE.getGenreDAO();
    private final MoodDAO moodDAO = Factory.INSTANCE.getMoodDAO();
    private final ArtistService artistService = Factory.INSTANCE.getArtistService();
    private final UserService userService = Factory.INSTANCE.getUserService();
    private final AudioStorageService storage;

    public SongService() { this(Factory.INSTANCE.getAudioStorageService()); }
    public SongService(AudioStorageService storage) { this.storage = Objects.requireNonNull(storage); }

    public List<Song> getPublicSongs() { return songDAO.findAllPublic(); }
    public List<Genre> getGenres() { return genreDAO.findAll(); }
    public List<Mood> getMoods() { return moodDAO.findAll(); }
    public List<Song> searchSongs(String query) {
        return query == null || query.isBlank() ? List.of() : songDAO.search(query.trim());
    }
    public List<Song> findByArtist(String name) {
        return name == null || name.isBlank() ? List.of() : songDAO.findByArtist(name.trim());
    }
    public List<Song> findByAlbum(String title) {
        return title == null || title.isBlank() ? List.of() : songDAO.findByAlbum(title.trim());
    }
    public List<Song> findByGenre(String genre) {
        return genre == null || genre.isBlank() ? List.of() : songDAO.findByGenre(genre.trim());
    }
    public List<Song> findByMood(String mood) {
        return mood == null || mood.isBlank() ? List.of() : songDAO.findByMood(mood.trim());
    }
    public List<Song> getManagedSongs(long userId, long artistId) {
        artistService.requireManagedArtist(userId, artistId);
        return songDAO.findLocalByArtistId(artistId);
    }
    public Song getSongById(long userId, long songId) {
        userService.requireActiveUser(userId);
        Song song = songDAO.findById(songId);
        if (song == null || !canAccessSong(userId, song)) {
            throw new IllegalArgumentException("Song is not available.");
        }
        return song;
    }
    public boolean canAccessSong(long userId, Song song) {
        if (song == null) return false;
        userService.requireActiveUser(userId);
        return song.isPublic() || artistService.managesArtist(userId, song.getArtistId());
    }
    // Metadata only; GUI uploads must use SongUploadService.upload().
    public Song createLocalSong(long userId, Song song) {
        if (song == null || song.getId() != null || song.getJamendoId() != null) {
            throw new IllegalArgumentException("A new local song is required.");
        }
        artistService.requireManagedArtist(userId, song.getArtistId());
        if (song.getLocalAudioPath() == null || song.getLocalAudioPath().isBlank()) {
            throw new IllegalArgumentException("Local audio path is required.");
        }
        validateMetadata(song);
        song.setUploadedByUserId(userId);
        song.setAudioUrl(null);
        song.setLicenseUrl(null);
        song.setJamendoPageUrl(null);
        return songDAO.create(song);
    }
    public Song updateSong(long userId, long songId, String title, Long albumId,
                           Long genreId, Long moodId, boolean isPublic) {
        Song song = requireManagedLocalSong(userId, songId);
        return updateMetadata(song, title, albumId, genreId, moodId, isPublic);
    }
    public Song updateSong(long userId, long songId, String title, Long albumId,
                           Long genreId, Long moodId, String coverUrl, boolean isPublic) {
        Song song = requireManagedLocalSong(userId, songId);
        song.setCoverUrl(coverUrl == null || coverUrl.isBlank() ? null : coverUrl.trim());
        return updateMetadata(song, title, albumId, genreId, moodId, isPublic);
    }
    Song updateMetadata(Song song, String title, Long albumId,
                        Long genreId, Long moodId, boolean isPublic) {
        song.setTitle(title);
        song.setAlbumId(albumId);
        song.setGenreId(genreId);
        song.setMoodId(moodId);
        song.setPublic(isPublic);
        validateMetadata(song);
        return songDAO.update(song);
    }
    public void deleteSong(long userId, long songId) {
        TransactionTemplate transaction = new TransactionTemplate(
                new DataSourceTransactionManager(DatabaseConnection.getDataSource()));
        transaction.executeWithoutResult(status -> {
            Song song = requireManagedLocalSong(userId, songId);
            songDAO.delete(songId);
            // Delete the file only after the actual database transaction commits.
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    storage.cleanup(song.getLocalAudioPath());
                }
            });
        });
    }
    Song requireManagedLocalSong(long userId, long songId) {
        // Inside an edit/delete transaction, keep the old file path stable until commit.
        Song song = songDAO.findByIdForUpdate(songId);
        if (song == null || song.getJamendoId() != null) {
            throw new IllegalArgumentException("Local song not found.");
        }
        artistService.requireManagedArtist(userId, song.getArtistId());
        return song;
    }
    private void validateMetadata(Song song) {
        if (song.getTitle() == null || song.getTitle().isBlank() || song.getTitle().trim().length() > 255) {
            throw new IllegalArgumentException("Invalid song title.");
        }
        song.setTitle(song.getTitle().trim());
        if (song.getDurationSeconds() != null && song.getDurationSeconds() <= 0) {
            throw new IllegalArgumentException("Duration must be positive.");
        }
        if (song.getAlbumId() != null) {
            Album album = albumDAO.findById(song.getAlbumId());
            if (album == null || album.getArtistId() != song.getArtistId()) {
                throw new IllegalArgumentException("Album must belong to the same artist.");
            }
        }
        if (song.getGenreId() != null && genreDAO.findById(song.getGenreId()) == null) {
            throw new IllegalArgumentException("Unknown genre.");
        }
        if (song.getMoodId() != null && moodDAO.findById(song.getMoodId()) == null) {
            throw new IllegalArgumentException("Unknown mood.");
        }
    }
}
