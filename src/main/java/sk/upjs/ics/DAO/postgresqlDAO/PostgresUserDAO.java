package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

public class PostgresUserDAO implements UserDAO {

    @Override
    public User create(User user) {
        String sql = """
                INSERT INTO users
                    (username, email, password_hash, role, active)
                VALUES (?, ?, ?, ?, ?)
                RETURNING *
                """;

        return findOne(
                sql,
                user.getUsername(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole().name(),
                user.isActive()
        );
    }

    @Override
    public User update(User user) {
        String sql = """
                UPDATE users
                SET username = ?,
                    email = ?,
                    password_hash = ?,
                    role = ?,
                    active = ?
                WHERE id = ?
                RETURNING *
                """;

        User updatedUser = findOne(
                sql,
                user.getUsername(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole().name(),
                user.isActive(),
                user.getId()
        );

        if (updatedUser == null) {
            throw new IllegalArgumentException("User not found.");
        }

        return updatedUser;
    }

    @Override
    public User findById(Long id) {
        String sql = """
                SELECT * FROM users
                WHERE id = ?
                """;

        return findOne(sql, id);
    }

    @Override
    public User findByEmail(String email) {
        String sql = """
                SELECT * FROM users
                WHERE LOWER(email) = LOWER(?)
                """;

        return findOne(sql, email);
    }

    @Override
    public User findByUsernameOrEmail(String usernameOrEmail) {
        String sql = """
                SELECT * FROM users
                WHERE LOWER(username) = LOWER(?)
                   OR LOWER(email) = LOWER(?)
                """;

        return findOne(sql, usernameOrEmail, usernameOrEmail);
    }

    @Override
    public void deactivate(Long id) {
        String sql = """
                UPDATE users
                SET active = FALSE
                WHERE id = ?
                """;

        executeUpdate(sql, id);
    }

    @Override
    public User reactivate(Long id) {
        String sql = """
                UPDATE users
                SET active = TRUE
                WHERE id = ?
                RETURNING *
                """;

        return findOne(sql, id);
    }

    @Override
    public void delete(Long id) {
        String sql = """
                DELETE FROM users
                WHERE id = ?
                """;

        executeUpdate(sql, id);
    }

    private User findOne(String sql, Object... params) {
        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            setParameters(statement, params);

            try (ResultSet rs = statement.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                User user = mapUser(rs);

                if (rs.next()) {
                    throw new IllegalStateException(
                            "Multiple users match the query.");
                }

                return user;
            }

        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException(
                        "Username or email is already registered.", e);
            }

            throw new IllegalStateException(
                    "Could not execute user database operation.", e);
        }
    }

    private int executeUpdate(String sql, Object... params) {
        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            setParameters(statement, params);

            return statement.executeUpdate();

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not modify user data.", e);
        }
    }

    private void setParameters(
            PreparedStatement statement,
            Object... params) throws SQLException {

        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User user = new User();

        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));

        user.setRole(
                User.Role.valueOf(rs.getString("role")));

        user.setActive(rs.getBoolean("active"));

        user.setCreatedAt(
                rs.getObject("created_at", OffsetDateTime.class));

        user.setUpdatedAt(
                rs.getObject("updated_at", OffsetDateTime.class));

        return user;
    }
}
