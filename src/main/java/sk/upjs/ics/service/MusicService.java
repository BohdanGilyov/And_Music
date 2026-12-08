package sk.upjs.ics.service;

import sk.upjs.ics.DAO.postgresqlDAO.JamendoImportDAO;
import sk.upjs.ics.api.JamendoClient;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Song;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

public class MusicService {
    private final JamendoClient jamendoClient;
    private final JamendoImportDAO importDAO;

    public MusicService(JamendoClient jamendoClient, JamendoImportDAO importDAO) {
        this.jamendoClient = jamendoClient;
        this.importDAO = importDAO;
    }
    public List<JamendoTrack> search(String query) throws IOException, InterruptedException {
        return query == null || query.isBlank() ? List.of() : jamendoClient.search(query.trim());
    }
    public long importTrack(JamendoTrack track) throws SQLException {
        if (track == null || track.id() <= 0 || track.artistId() <= 0
                || track.name() == null || track.name().isBlank()
                || track.artistName() == null || track.artistName().isBlank()
                || (track.albumId() != null && (track.albumId() <= 0
                    || track.albumName() == null || track.albumName().isBlank()))) {
            throw new IllegalArgumentException("Invalid Jamendo track metadata.");
        }
        return importDAO.save(track);
    }
    public Song importSong(JamendoTrack track) throws SQLException {
        long songId = importTrack(track);
        return Factory.INSTANCE.getSongDAO().findById(songId);
    }
}
