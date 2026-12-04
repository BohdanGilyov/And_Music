package sk.upjs.ics.api;

import java.util.List;

public class JamendoTest {

    public static void main(String[] args) throws Exception {

        JamendoClient client = new JamendoClient();

        List<JamendoTrack> tracks =
                client.search("rock");

        System.out.println("Jamendo connected!");
        System.out.println("Tracks found: " + tracks.size());
        System.out.println();

        for (JamendoTrack track : tracks) {

            System.out.println("ID: " + track.id());
            System.out.println("Title: " + track.name());
            System.out.println("Artist: " + track.artistName());
            System.out.println("Album: " + track.albumName());
            System.out.println("Duration: " + track.duration());
            System.out.println("Audio: " + track.audio());
            System.out.println("Cover: " + track.image());

            System.out.println("-------------------------");
        }
    }
}