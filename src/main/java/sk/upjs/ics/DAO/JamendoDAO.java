package sk.upjs.ics.DAO;

import sk.upjs.ics.api.JamendoTrack;
import java.io.IOException;
import java.util.List;

public interface JamendoDAO {
    List<JamendoTrack> search(String query) throws IOException, InterruptedException;
}
