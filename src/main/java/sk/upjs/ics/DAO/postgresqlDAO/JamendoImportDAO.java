package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.api.JamendoTrack;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JamendoImportDAO {
    public long save(JamendoTrack track) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long artistId = saveArtist(connection, track);
                Long albumId = null;
                if (track.albumId() != null) {
                    albumId = saveAlbum(
                            connection, track, artistId
                    );
                }
                long songId = saveSong(
                        connection, track, artistId, albumId
                );
                connection.commit();
                return songId;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private long saveArtist(Connection connection, JamendoTrack track) throws SQLException {
        String sql = """
                INSERT INTO artists (jamendo_id, name)
                VALUES (?, ?)
                ON CONFLICT (jamendo_id)
                DO UPDATE SET
                    name = EXCLUDED.name
                RETURNING id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, track.artistId());
            statement.setString(2, track.artistName());
            return executeReturningId(statement);
        }
    }

    private long saveAlbum(Connection connection, JamendoTrack track, long artistId) throws SQLException {
        String sql = """
                INSERT INTO albums (
                    jamendo_id,
                    artist_id,
                    title,
                    cover_url
                )
                VALUES (?, ?, ?, ?)
                ON CONFLICT (jamendo_id)
                DO UPDATE SET
                    title = EXCLUDED.title,
                    cover_url = EXCLUDED.cover_url
                RETURNING id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, track.albumId());
            statement.setLong(2, artistId);
            statement.setString(3, track.albumName());
            statement.setString(4, track.albumImage());
            return executeReturningId(statement);
        }
    }

    private long saveSong(Connection connection, JamendoTrack track, long artistId, Long albumId) throws SQLException {
        String sql = """
                INSERT INTO songs (
                    jamendo_id,
                    artist_id,
                    album_id,
                    title,
                    duration_seconds,
                    cover_url,
                    audio_url,
                    license_url,
                    jamendo_page_url
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (jamendo_id)
                DO UPDATE SET
                    title = EXCLUDED.title,
                    artist_id = EXCLUDED.artist_id,
                    album_id = EXCLUDED.album_id,
                    duration_seconds = EXCLUDED.duration_seconds,
                    cover_url = EXCLUDED.cover_url,
                    audio_url = EXCLUDED.audio_url,
                    license_url = EXCLUDED.license_url,
                    jamendo_page_url = EXCLUDED.jamendo_page_url
                RETURNING id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, track.id());
            statement.setLong(2, artistId);
            statement.setObject(3, albumId);
            statement.setString(4, track.name());
            if (track.duration() > 0) {
                statement.setInt(5, track.duration());
            } else {
                statement.setNull(5, java.sql.Types.INTEGER);
            }
            statement.setString(6, track.image());
            statement.setString(7, track.audio());
            statement.setString(8, track.licenseUrl());
            statement.setString(9, track.shareUrl());
            return executeReturningId(statement);
        }
    }

    private long executeReturningId(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getLong("id");
            }
            throw new SQLException("Failed to retrieve generated ID");
        }
    }
}