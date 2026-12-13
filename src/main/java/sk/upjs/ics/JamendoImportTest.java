package sk.upjs.ics;

import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.service.MusicService;
import java.util.List;

public class JamendoImportTest {

    public static void main(String[] args) throws Exception {
        try {
            checkImport();
        } finally {
            DatabaseConnection.close();
        }
    }

    private static void checkImport() throws Exception {
        MusicService service = Factory.INSTANCE.getMusicService();
        List<JamendoTrack> tracks = service.search("rock");

        if (tracks.isEmpty()) {
            System.out.println("No tracks found");
            return;
        }

        JamendoTrack track = tracks.get(0);

        System.out.println("Title: " + track.name());
        System.out.println("Artist: " + track.artistName());
        System.out.println("Jamendo ID: " + track.id());

        long firstId = service.importTrack(track);

        System.out.println("PostgreSQL ID: " + firstId);

        long secondId = service.importTrack(track);

        System.out.println("Repeated import ID: " + secondId);

        if (firstId != secondId) {
            throw new IllegalStateException("Duplicate song detected");
        }

        System.out.println("Import successful!");
        System.out.println("No duplicates created!");
    }
}