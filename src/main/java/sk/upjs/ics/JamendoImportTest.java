package sk.upjs.ics;

import sk.upjs.ics.api.JamendoClient;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.DAO.postgresqlDAO.JamendoImportDAO;
import java.util.List;

public class JamendoImportTest {

    public static void main(String[] args) throws Exception {
        JamendoClient client = new JamendoClient();
        JamendoImportDAO importDAO = new JamendoImportDAO();
        List<JamendoTrack> tracks = client.search("rock");

        if (tracks.isEmpty()) {
            System.out.println("No tracks found");
            return;
        }

        JamendoTrack track = tracks.get(0);

        System.out.println("Title: " + track.name());
        System.out.println("Artist: " + track.artistName());
        System.out.println("Jamendo ID: " + track.id());

        long firstId = importDAO.save(track);

        System.out.println("PostgreSQL ID: " + firstId);

        long secondId = importDAO.save(track);

        System.out.println("Repeated import ID: " + secondId);

        if (firstId != secondId) {
            throw new IllegalStateException("Duplicate song detected");
        }

        System.out.println("Import successful!");
        System.out.println("No duplicates created!");
    }
}