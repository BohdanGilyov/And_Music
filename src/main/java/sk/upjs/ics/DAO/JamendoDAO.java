package sk.upjs.ics.DAO;

import sk.upjs.ics.api.JamendoTrack;
import java.io.IOException;
import java.util.List;

public interface JamendoDAO {
    List<JamendoTrack> search(String query) throws IOException, InterruptedException;

    default List<JamendoTrack> search(String query, List<String> tags)
            throws IOException, InterruptedException {
        if (tags.isEmpty()) return search(query);
        throw new IOException("Tag search is not supported by this Jamendo provider.");
    }

    /** A page of new discovery candidates, optionally filtered by artist or tag. */
    default List<JamendoTrack> discover(Long artistId, String tag, int offset, int limit, boolean recent)
            throws IOException, InterruptedException {
        throw new IOException("Discovery is not supported by this Jamendo provider.");
    }
}
