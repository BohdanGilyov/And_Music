package sk.upjs.ics.service;

import sk.upjs.ics.DAO.postgresqlDAO.JamendoImportDAO;
import sk.upjs.ics.api.JamendoClient;
import sk.upjs.ics.api.JamendoTrack;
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
        return jamendoClient.search(query);
    }

    public long importTrack(JamendoTrack track) throws SQLException {
        return importDAO.save(track);
    }

}