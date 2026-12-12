package sk.upjs.ics.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.model.*;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class SongUploadServiceTest extends ServiceTestBase {
    @TempDir Path temp;
    private AudioStorageService storage;
    private SongService songs;
    private SongUploadService uploads;
    private Path source;

    @BeforeEach void setupStorage() throws Exception {
        storage = new AudioStorageService(temp.resolve("uploads"), 1024);
        songs = new SongService(storage);
        uploads = new SongUploadService(storage, songs, factory.getArtistService());
        source = Files.write(temp.resolve("original.mp3"), AudioStorageServiceTest.mp3Header());
    }

    @Test void savesMetadataAndMakesPublicSongSearchable() throws Exception {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Album album = factory.getAlbumService().createAlbum(musician.getId(), artist.getId(), "Test album", null, null);
        Long genreId = factory.getGenreDAO().findByName("Rock").getId();
        Long moodId = factory.getMoodDAO().findByName("Happy").getId();
        String title = uniqueName();
        Song song = uploads.upload(musician.getId(), artist.getId(), source, title,
                album.getId(), genreId, moodId, 120, "https://example.com/cover.jpg", true);
        Song saved = factory.getSongDAO().findById(song.getId());
        assertEquals(title, saved.getTitle());
        assertEquals(musician.getId(), saved.getUploadedByUserId());
        assertEquals(album.getId(), saved.getAlbumId());
        assertEquals(genreId, saved.getGenreId());
        assertEquals(moodId, saved.getMoodId());
        assertEquals(120, saved.getDurationSeconds().intValue());
        assertEquals("https://example.com/cover.jpg", saved.getCoverUrl());
        assertNull(saved.getJamendoId());
        assertNull(saved.getAudioUrl());
        assertArrayEquals(Files.readAllBytes(source), Files.readAllBytes(Path.of(saved.getLocalAudioPath())));
        assertTrue(songs.searchSongs(title).stream().anyMatch(s -> s.getId().equals(saved.getId())));
    }

    @Test void privateSongsAreVisibleOnlyThroughAuthorizedManagement() throws Exception {
        User musician = newMusician();
        User manager = newMusician();
        User stranger = newMusician();
        Artist artist = newArtist(musician);
        factory.getArtistService().addManager(musician.getId(), artist.getId(), manager.getId());
        Song song = uploads.upload(musician.getId(), artist.getId(), source, uniqueName(), null, null, null, null, null, false);
        assertTrue(songs.searchSongs(song.getTitle()).isEmpty());
        assertEquals(song.getId(), songs.getManagedSongs(manager.getId(), artist.getId()).getFirst().getId());
        assertThrows(IllegalArgumentException.class, () -> songs.getManagedSongs(stranger.getId(), artist.getId()));
        assertThrows(IllegalArgumentException.class, () -> songs.getSongById(stranger.getId(), song.getId()));
        assertTrue(songs.updateSong(manager.getId(), song.getId(), song.getTitle(), null, null, null, true).isPublic());
    }

    @Test void rejectsUnauthorizedUploadBeforeCreatingFiles() {
        User musician = newMusician();
        User listener = newUser();
        User stranger = newMusician();
        Artist artist = newArtist(musician);
        assertThrows(IllegalArgumentException.class, () -> uploads.upload(listener.getId(), artist.getId(), source,
                "Song", null, null, null, null, null, true));
        assertThrows(IllegalArgumentException.class, () -> uploads.upload(stranger.getId(), artist.getId(), source,
                "Song", null, null, null, null, null, true));
        assertFalse(Files.exists(storage.getDirectory()));
    }

    @Test void removesCopiedFileOnMetadataFailureAndRollback() throws Exception {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Artist other = newArtist(musician);
        Album album = factory.getAlbumService().createAlbum(musician.getId(), other.getId(), "Other album", null, null);
        assertThrows(IllegalArgumentException.class, () -> uploads.upload(musician.getId(), artist.getId(), source,
                "Wrong album", album.getId(), null, null, null, null, true));
        // The upload joins the base transaction, so cleanup occurs on actual rollback.
        rollback();
        try (var files = Files.list(storage.getDirectory())) { assertEquals(0, files.count()); }
        assertTrue(Files.exists(source));
    }

    @Test void removesCopiedFileWhenOuterTransactionRollsBack() throws Exception {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Song song = uploads.upload(musician.getId(), artist.getId(), source, uniqueName(), null, null, null, null, null, true);
        Path copied = Path.of(song.getLocalAudioPath());
        assertTrue(Files.exists(copied));
        rollback();
        assertFalse(Files.exists(copied));
        assertNull(factory.getSongDAO().findById(song.getId()));
        assertTrue(Files.exists(source));
    }

    @Test void deletionPreservesFileOnRollbackAndRemovesItOnCommit() throws Exception {
        // End the test's outer transaction so we can exercise real commits in the disposable DB.
        rollback();
        User musician = newMusician();
        Artist artist = null;
        try {
            artist = newArtist(musician);
            Song song = uploads.upload(musician.getId(), artist.getId(), source, uniqueName(), null, null, null, null, null, true);
            Path copied = Path.of(song.getLocalAudioPath());
            TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(DatabaseConnection.getDataSource()));
            tx.executeWithoutResult(status -> {
                songs.deleteSong(musician.getId(), song.getId());
                assertTrue(Files.exists(copied));
                status.setRollbackOnly();
            });
            assertNotNull(factory.getSongDAO().findById(song.getId()));
            assertTrue(Files.exists(copied));
            songs.deleteSong(musician.getId(), song.getId());
            assertNull(factory.getSongDAO().findById(song.getId()));
            assertFalse(Files.exists(copied));
            assertTrue(Files.exists(source));
        } finally {
            if (artist != null) factory.getArtistDAO().delete(artist.getId());
            factory.getUserDAO().delete(musician.getId());
        }
    }

    @Test void replacementFollowsCommitAndRollback() throws Exception {
        rollback();
        User owner = newMusician();
        Artist artist = newArtist(owner);
        try {
            var song = uploads.upload(owner.getId(), artist.getId(), source, "Before",
                    null, null, null, 14, null, true);
            Path old = Path.of(song.getLocalAudioPath());
            Path replacement = Files.write(temp.resolve("new.mp3"), AudioStorageServiceTest.mp3Header());
            Files.write(replacement, new byte[]{1, 2, 3}, java.nio.file.StandardOpenOption.APPEND);
            var tx = new TransactionTemplate(new DataSourceTransactionManager(DatabaseConnection.getDataSource()));
            Path discarded = tx.execute(status -> {
                try {
                    Song edited = uploads.edit(owner.getId(), song.getId(), replacement, "Rollback",
                            null, null, null, 6, null, false);
                    assertTrue(Files.exists(old));
                    status.setRollbackOnly();
                    return Path.of(edited.getLocalAudioPath());
                } catch (java.io.IOException error) {
                    throw new java.io.UncheckedIOException(error);
                }
            });
            assertFalse(Files.exists(discarded));
            assertTrue(Files.exists(old));
            assertEquals(14, factory.getSongDAO().findById(song.getId()).getDurationSeconds());
            uploads.edit(owner.getId(), song.getId(), replacement, "After", null, null, null, 6, null, false);
            var saved = factory.getSongDAO().findById(song.getId());
            assertEquals("After", saved.getTitle());
            assertEquals(6, saved.getDurationSeconds());
            assertFalse(saved.isPublic());
            assertFalse(Files.exists(old));
            assertTrue(Files.exists(source));
            assertArrayEquals(Files.readAllBytes(replacement), Files.readAllBytes(Path.of(saved.getLocalAudioPath())));
            var metadataOnly = uploads.edit(owner.getId(), saved.getId(), null, "Rename",
                    null, null, null, null, null, true);
            assertNull(metadataOnly.getDurationSeconds());
            assertEquals(saved.getLocalAudioPath(), metadataOnly.getLocalAudioPath());
            assertTrue(Files.exists(Path.of(metadataOnly.getLocalAudioPath())));
        } finally {
            factory.getArtistDAO().delete(artist.getId());
            factory.getUserDAO().delete(owner.getId());
        }
    }

    @Test void rejectsUnauthorizedEditsBeforeCopying() throws Exception {
        var owner = newMusician();
        var artist = newArtist(owner);
        var other = newMusician();
        var song = newSong(owner, artist, true);
        assertThrows(IllegalArgumentException.class, () -> uploads.edit(other.getId(), song.getId(), source,
                "Not allowed", null, null, null, 6, null, true));
        assertFalse(Files.exists(storage.getDirectory()));
    }
}
