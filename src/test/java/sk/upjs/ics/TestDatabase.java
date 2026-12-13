package sk.upjs.ics;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/** A single disposable PostgreSQL container for all integration tests in this JVM. */
public final class TestDatabase implements BeforeAllCallback {
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17")
            .withDatabaseName("and_music_test")
            .withUsername("test_user")
            .withPassword("test_password")
            .withCopyFileToContainer(
                    MountableFile.forClasspathResource("and_music_schema.sql"),
                    "/docker-entrypoint-initdb.d/001-schema.sql");

    @Override
    public void beforeAll(ExtensionContext context) {
        var store = context.getRoot().getStore(ExtensionContext.Namespace.GLOBAL);
        if (store.get(TestDatabase.class) != null) return;
        POSTGRES.start();
        try {
            DatabaseConnection.configure(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
            // Only mark the database ready after configuration succeeds.
            store.put(TestDatabase.class, (AutoCloseable) TestDatabase::close);
        } catch (RuntimeException | Error failure) {
            close();
            throw failure;
        }
    }

    private static void close() {
        try {
            DatabaseConnection.close();
        } finally {
            POSTGRES.stop();
        }
    }
}
