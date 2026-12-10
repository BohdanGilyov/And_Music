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
        TransactionTemplate transaction = new TransactionTemplate(
                new DataSourceTransactionManager(DatabaseConnection.getDataSource()));
        try {
            return transaction.execute(status -> {
                Path saved;
                try {
                    saved = storage.store(source);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
                String path = saved.toString();
                // Also works when this method participates in an outer transaction.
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
                song.setLocalAudioPath(path);
                return songs.createLocalSong(userId, song);
            });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }
}
