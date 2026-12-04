package sk.upjs.ics;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
            "jdbc:postgresql://127.0.0.1:"
                    + System.getenv().getOrDefault("DB_PORT", "5433")
                    + "/and_music";

    private static final String USER = "postgres";

    private static final String PASSWORD = System.getenv("DB_PASSWORD");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                URL, USER, PASSWORD
        );
    }
}