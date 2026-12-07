package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.ArtistDAO;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.model.Artist;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;

public class PostgresArtistDAO implements ArtistDAO {

    @Override
    public Artist findById(long id) {
        String sql = """
                SELECT * FROM artists
                WHERE id = ?
                """;

        return findOne(sql, id);
    }

    @Override
    public Artist findByJamendoId(long jamendoId) {
        String sql = """
                SELECT * FROM artists
                WHERE jamendo_id = ?
                """;

        return findOne(sql, jamendoId);
    }

    @Override
    public List<Artist> findAll() {
        String sql = """
                SELECT * FROM artists
                ORDER BY name, id
                """;

        return findMany(sql);
    }

    @Override
    public List<Artist> findByName(String name) {
        String sql = """
                SELECT * FROM artists
                WHERE STRPOS(LOWER(name), LOWER(?)) > 0
                ORDER BY name, id
                """;

        return findMany(sql, name);
    }

    @Override
    public void create(Artist artist) {
        String sql = """
                INSERT INTO artists
                    (jamendo_id, name, description)
                VALUES (?, ?, ?)
                RETURNING id
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setObject(1, artist.getJamendoId());
            statement.setString(2, artist.getName());
            statement.setString(3, artist.getDescription());

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    artist.setId(rs.getLong("id"));
                } else {
                    throw new IllegalStateException(
                            "Artist was not created.");
                }
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not create artist.", e);
        }
    }

    @Override
    public void update(Artist artist) {
        String sql = """
                UPDATE artists
                SET jamendo_id = ?,
                    name = ?,
                    description = ?
                WHERE id = ?
                """;

        int affectedRows = executeUpdate(
                sql,
                artist.getJamendoId(),
                artist.getName(),
                artist.getDescription(),
                artist.getId()
        );

        if (affectedRows == 0) {
            throw new IllegalArgumentException(
                    "Artist not found.");
        }
    }

    @Override
    public void delete(long id) {
        String sql = """
                DELETE FROM artists
                WHERE id = ?
                """;

        executeUpdate(sql, id);
    }

    @Override
    public List<Artist> findByUserId(long userId) {
        String sql = """
                SELECT a.*
                FROM artists a
                JOIN user_artists ua
                    ON a.id = ua.artist_id
                WHERE ua.user_id = ?
                ORDER BY a.name, a.id
                """;

        return findMany(sql, userId);
    }

    @Override
    public void addArtistToUser(long userId, long artistId) {
        String sql = """
                INSERT INTO user_artists
                    (user_id, artist_id)
                VALUES (?, ?)
                ON CONFLICT (user_id, artist_id)
                DO NOTHING
                """;

        executeUpdate(sql, userId, artistId);
    }

    @Override
    public void removeArtistFromUser(
            long userId, long artistId) {

        String sql = """
                DELETE FROM user_artists
                WHERE user_id = ?
                  AND artist_id = ?
                """;

        executeUpdate(sql, userId, artistId);
    }

    private Artist findOne(String sql, Object... params) {
        List<Artist> artists = findMany(sql, params);

        return artists.isEmpty() ? null : artists.getFirst();
    }

    private List<Artist> findMany(String sql, Object... params) {
        List<Artist> artists = new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            setParameters(statement, params);

            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    artists.add(mapArtist(rs));
                }
            }

            return artists;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not load artists.", e);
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
                    "Could not modify artist data.", e);
        }
    }

    private void setParameters(
            PreparedStatement statement,
            Object... params) throws SQLException {

        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
    }

    private Artist mapArtist(ResultSet rs) throws SQLException {
        Artist artist = new Artist();

        artist.setId(rs.getLong("id"));

        artist.setJamendoId(
                rs.getObject("jamendo_id", Long.class));

        artist.setName(rs.getString("name"));
        artist.setDescription(rs.getString("description"));

        return artist;
    }
}
