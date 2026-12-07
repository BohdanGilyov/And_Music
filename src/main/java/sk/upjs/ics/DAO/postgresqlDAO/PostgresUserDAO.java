package sk.upjs.ics.DAO.postgresqlDAO;

import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.model.User;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;

public class PostgresUserDAO implements UserDAO {
    private final JdbcTemplate jdbcTemplate = DatabaseConnection.getJdbcTemplate();

    @Override
    public User create(User user) {
        try {
            return findOne("""
                    INSERT INTO users (username, email, password_hash, role, active)
                    VALUES (?, ?, ?, ?, ?) RETURNING *
                    """, user.getUsername(), user.getEmail(), user.getPasswordHash(),
                    user.getRole().name(), user.isActive());
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Username or email is already registered.", e);
        }
    }

    @Override
    public User update(User user) {
        try {
            User updated = findOne("""
                    UPDATE users SET username = ?, email = ?, password_hash = ?, role = ?, active = ?
                    WHERE id = ? RETURNING *
                    """, user.getUsername(), user.getEmail(), user.getPasswordHash(),
                    user.getRole().name(), user.isActive(), user.getId());
            if (updated == null) {
                throw new IllegalArgumentException("User not found.");
            }
            return updated;
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Username or email is already registered.", e);
        }
    }

    @Override
    public User findById(Long id) {
        return findOne("SELECT * FROM users WHERE id = ?", id);
    }

    @Override
    public User findByEmail(String email) {
        return findOne("SELECT * FROM users WHERE LOWER(email) = LOWER(?)", email);
    }

    @Override
    public User findByUsernameOrEmail(String usernameOrEmail) {
        return findOne("SELECT * FROM users WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)", usernameOrEmail, usernameOrEmail);
    }

    @Override
    public User reactivate(Long id) {
        return findOne("UPDATE users SET active = TRUE WHERE id = ? RETURNING *", id);
    }

    @Override
    public void deactivate(Long id) {
        jdbcTemplate.update("UPDATE users SET active = FALSE WHERE id = ?", id);
    }

    @Override
    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
    }

    private User findOne(String sql, Object... args) {
        List<User> rows = jdbcTemplate.query(sql, this::mapUser, args);
        if (rows.size() > 1) {
            throw new IllegalStateException("Multiple user rows match the query.");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private User mapUser(ResultSet rs, int rowNum) throws SQLException {
        User value = new User();
        value.setId(rs.getLong("id"));
        value.setUsername(rs.getString("username"));
        value.setEmail(rs.getString("email"));
        value.setPasswordHash(rs.getString("password_hash"));
        value.setRole(User.Role.valueOf(rs.getString("role")));
        value.setActive(rs.getBoolean("active"));
        value.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        value.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return value;
    }

}
