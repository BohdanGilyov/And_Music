package sk.upjs.ics;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnection {
    private static class Pool {
        private static final HikariDataSource DATA_SOURCE = createDataSource();
        private static final JdbcTemplate JDBC_TEMPLATE = new JdbcTemplate(DATA_SOURCE);
    }

    private static HikariDataSource createDataSource() {
        String port = System.getenv().getOrDefault("DB_PORT", "5433");
        String password = System.getenv("DB_PASSWORD");
        if (password == null || password.isEmpty()) {
            throw new IllegalStateException("Set DB_PASSWORD in the environment.");
        }
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://127.0.0.1:" + port + "/and_music");
        config.setUsername("postgres");
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(10000);
        HikariDataSource dataSource = new HikariDataSource(config);
        Runtime.getRuntime().addShutdownHook(new Thread(dataSource::close));
        return dataSource;
    }

    public static JdbcTemplate getJdbcTemplate() {
        return Pool.JDBC_TEMPLATE;
    }

    public static HikariDataSource getDataSource() {
        return Pool.DATA_SOURCE;
    }

    // Kept for DatabaseTest and existing code; close() returns a connection to the pool.
    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }
}
