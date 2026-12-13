package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.TestDatabase;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.*;
import java.util.UUID;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestDatabase.class)
abstract class DaoTestBase {
    private final Random random = new Random();

    protected JdbcTemplate jdbcTemplate;

    private DataSourceTransactionManager manager;

    private TransactionStatus transaction;

    @BeforeEach
    void beginTransaction() {
        jdbcTemplate = DatabaseConnection.getJdbcTemplate();

        assertEquals("and_music_test",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()", String.class));

        manager = new DataSourceTransactionManager(
                DatabaseConnection.getDataSource());

        transaction = manager.getTransaction(
                new DefaultTransactionDefinition());
    }

    @AfterEach
    void rollbackTestTransaction() {
        if (transaction != null && !transaction.isCompleted()) {
            manager.rollback(transaction);
        }
    }

    protected String uniqueName() { return "test_" + UUID.randomUUID(); }
    protected long externalId() {
        return random.nextLong(1_000_000_000_000L, Long.MAX_VALUE);
    }
    protected User newUser() {
        User user = new User();
        user.setUsername(uniqueName());
        user.setEmail(user.getUsername() + "@example.com");
        user.setPasswordHash("test_hash");
        return Factory.INSTANCE.getUserDAO().create(user);
    }
    protected Artist newArtist() {
        Artist artist = new Artist();
        artist.setName(uniqueName());
        artist.setDescription("Test description");
        Factory.INSTANCE.getArtistDAO().create(artist);
        return artist;
    }
    protected Album newAlbum(Artist artist) {
        Album album = new Album();
        album.setArtistId(artist.getId());
        album.setTitle(uniqueName());
        Factory.INSTANCE.getAlbumDAO().create(album);
        return album;
    }
    protected Song newSong(Artist artist) {
        Song song = new Song();
        song.setArtistId(artist.getId());
        song.setTitle(uniqueName());
        return Factory.INSTANCE.getSongDAO().create(song);
    }
    protected Playlist newPlaylist(User user) {
        Playlist playlist = new Playlist();
        playlist.setUserId(user.getId());
        playlist.setName(uniqueName());
        Factory.INSTANCE.getPlaylistDAO().create(playlist);
        return playlist;
    }
}
