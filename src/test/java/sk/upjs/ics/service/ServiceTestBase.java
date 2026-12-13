package sk.upjs.ics.service;

import sk.upjs.ics.TestDatabase;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.*;
import java.util.UUID;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(TestDatabase.class)
abstract class ServiceTestBase {
    private final Random random = new Random();

    protected final Factory factory = Factory.INSTANCE;
    private DataSourceTransactionManager manager;
    private TransactionStatus transaction;

    @BeforeEach
    void beginTransaction() {
        assertEquals("and_music_test",
                DatabaseConnection.getJdbcTemplate()
                        .queryForObject(
                                "SELECT current_database()", String.class));

        manager = new DataSourceTransactionManager(
                DatabaseConnection.getDataSource());

        transaction = manager.getTransaction(
                new DefaultTransactionDefinition());
    }

    @AfterEach
    void rollback() {
        if (transaction != null && !transaction.isCompleted()) manager.rollback(transaction);
    }
    protected long externalId() {
        return random.nextLong(1_000_000_000_000L, Long.MAX_VALUE);
    }
    protected String uniqueName() { return "test_" + UUID.randomUUID(); }
    protected User newUser() {
        User user = new User();
        user.setUsername(uniqueName());
        user.setEmail(user.getUsername() + "@example.com");
        user.setPasswordHash("test_hash");
        return factory.getUserDAO().create(user);
    }
    protected User newMusician() { return factory.getUserService().becomeArtist(newUser().getId()); }
    protected Artist newArtist(User musician) {
        return factory.getArtistService().createArtist(musician.getId(), uniqueName(), null);
    }
    protected Song newSong(User musician, Artist artist, boolean visible) {
        Song song = new Song();
        song.setArtistId(artist.getId());
        song.setTitle(uniqueName());
        song.setDurationSeconds(120);
        song.setLocalAudioPath("test.mp3");
        song.setPublic(visible);
        return factory.getSongService().createLocalSong(musician.getId(), song);
    }
}
