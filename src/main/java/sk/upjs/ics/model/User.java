package sk.upjs.ics.model;
import java.time.LocalDateTime;

public class User {

    private int id;
    private String username;
    private String email;
    private String passwordHash;
    private Role role;
    private LocalDateTime createdAt;

    private enum Role {
        LISTENER,
        CREATOR,
        ADMIN
    }

    /**
     * приклад з преднашки як створювати юзера
    public static User fromResultSet(ResultSet rs, String prefix) throws SQLException {
        var id = rs.getLong(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }

        return new User(
                id,
                rs.getString(prefix + "email"),
                rs.getString(prefix + "name"),
                rs.getString(prefix + "surname"),
                User.Gender.valueOf(rs.getString(prefix + "gender")),
                rs.getDate(prefix + "birth_date").toLocalDate(),
                User.Role.valueOf(rs.getString(prefix + "role")),
                rs.getBoolean(prefix + "active")
        );
    }*/
}




