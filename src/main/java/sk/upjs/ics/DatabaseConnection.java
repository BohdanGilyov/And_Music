package sk.upjs.ics;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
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
        if (password == null || password.isEmpty()) {
            throw new IllegalStateException("Set DB_PASSWORD in the environment.");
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
            String port = System.getenv().getOrDefault("DB_PORT", "5433");
            configure("jdbc:postgresql://127.0.0.1:" + port + "/and_music",
                    "postgres", System.getenv("DB_PASSWORD"));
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
