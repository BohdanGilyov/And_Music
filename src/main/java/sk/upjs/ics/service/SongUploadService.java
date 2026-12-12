package sk.upjs.ics.service;

import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.model.Song;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Objects;

/** Connects managed audio storage with the existing SongService business rules. */
public class SongUploadService {
    private final AudioStorageService storage;
    private final SongService songs;
    private final ArtistService artists;
    private final TransactionTemplate transaction = new TransactionTemplate(
            new DataSourceTransactionManager(DatabaseConnection.getDataSource()));

    public SongUploadService(AudioStorageService storage, SongService songs, ArtistService artists) {
        this.storage = Objects.requireNonNull(storage);
        this.songs = Objects.requireNonNull(songs);
        this.artists = Objects.requireNonNull(artists);
    }

    public Song upload(long userId, long artistId, Path source, String title,
                       Long albumId, Long genreId, Long moodId, Integer durationSeconds,
                       String coverUrl, boolean isPublic) throws IOException {
        // Reject unauthorized users before writing anything to disk.
        artists.requireManagedArtist(userId, artistId);
        Song song = new Song();
        song.setArtistId(artistId);
        song.setTitle(title);
        song.setAlbumId(albumId);
        song.setGenreId(genreId);
        song.setMoodId(moodId);
        song.setDurationSeconds(durationSeconds);
        song.setCoverUrl(coverUrl == null || coverUrl.isBlank() ? null : coverUrl.trim());
        song.setPublic(isPublic);
        try {
            return transaction.execute(status -> {
                song.setLocalAudioPath(storeForTransaction(source));
                return songs.createLocalSong(userId, song);
            });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    /** A null replacement keeps the existing audio. A blank duration in the form clears it. */
    public Song edit(long userId, long songId, Path replacement, String title,
                     Long albumId, Long genreId, Long moodId, Integer durationSeconds,
                     String coverUrl, boolean isPublic) throws IOException {
        try {
            return transaction.execute(status -> {
                Song song = songs.requireManagedLocalSong(userId, songId);
                if (replacement != null) {
                    String previous = song.getLocalAudioPath();
                    song.setLocalAudioPath(storeForTransaction(replacement));
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override public void afterCommit() { storage.cleanup(previous); }
                    });
                }
                song.setDurationSeconds(durationSeconds);
                song.setCoverUrl(coverUrl == null || coverUrl.isBlank() ? null : coverUrl.trim());
                return songs.updateMetadata(song, title, albumId, genreId, moodId, isPublic);
            });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    // The outermost transaction decides whether to keep the newly copied MP3.
    private String storeForTransaction(Path source) {
        String path;
        try {
            path = storage.store(source).toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        try {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) storage.cleanup(path);
                }
            });
        } catch (RuntimeException e) {
            storage.cleanup(path);
            throw e;
        }
        return path;
    }
}
