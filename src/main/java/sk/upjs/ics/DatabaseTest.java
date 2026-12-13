package sk.upjs.ics;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DatabaseTest {

    public static void main(String[] args) {

        String sql = "SELECT * FROM genres ORDER BY id";

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql);

             ResultSet resultSet =
                     statement.executeQuery()) {

            System.out.println("Database connected!");
            System.out.println("Genres:");

            while (resultSet.next()) {
                System.out.println(
                        resultSet.getLong("id") + " - " +
                                resultSet.getString("name")
                );
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DatabaseConnection.close();
        }
    }
}