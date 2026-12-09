package sk.upjs.ics;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/** A single disposable PostgreSQL container for all integration tests in this JVM. */
public final class TestDatabase {
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17")
            .withDatabaseName("and_music_test")
            .withUsername("test_user")
            .withPassword("test_password")
            .withCopyFileToContainer(
                    MountableFile.forClasspathResource("and_music_schema.sql"),
                    "/docker-entrypoint-initdb.d/001-schema.sql");

    static {
        POSTGRES.start();
        try {
            // No fallback to the application's database: a failed setup must fail the tests.
            DatabaseConnection.configure(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    DatabaseConnection.close();
                } finally {
                    POSTGRES.stop();
                }
            }));
        } catch (RuntimeException | Error failure) {
            DatabaseConnection.close();
            POSTGRES.stop();
            throw failure;
        }
    }

    private TestDatabase() { }

    // Invoking this method initializes the class once, before DAO fields are initialized.
    public static void start() { }
}
