package sk.upjs.ics;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnection {
    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbcTemplate;

    /** Configure the data source before any DAO is created. Used by integration tests. */
    public static synchronized void configure(String jdbcUrl, String username, String password) {
        if (dataSource != null) {
            throw new IllegalStateException("Database connection is already configured.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("Set DB_PASSWORD in the environment or local configuration.");
        }
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(10000);
        dataSource = new HikariDataSource(config);
        jdbcTemplate = new JdbcTemplate(dataSource);
        Runtime.getRuntime().addShutdownHook(new Thread(DatabaseConnection::close));
    }

    private static void initializeIfNeeded() {
        if (dataSource == null) {
            // Match Compose when Maven is launched without exporting DB_* in the shell.
            // Dotenv gives process variables precedence and does not execute shell commands.
            Dotenv config = Dotenv.configure().ignoreIfMissing().ignoreIfMalformed().load();
            String port = config.get("DB_PORT", "5433").split("\\s+#", 2)[0].trim();
            if (port.isEmpty()) port = "5433";
            if (!port.matches("[0-9]{1,5}") || Integer.parseInt(port) < 1 || Integer.parseInt(port) > 65535) {
                throw new IllegalStateException("Invalid DB_PORT.");
            }
            configure("jdbc:postgresql://127.0.0.1:" + port + "/and_music",
                    "postgres", config.get("DB_PASSWORD"));
        }
    }

    public static synchronized JdbcTemplate getJdbcTemplate() {
        initializeIfNeeded();
        return jdbcTemplate;
    }

    public static synchronized HikariDataSource getDataSource() {
        initializeIfNeeded();
        return dataSource;
    }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public static synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
