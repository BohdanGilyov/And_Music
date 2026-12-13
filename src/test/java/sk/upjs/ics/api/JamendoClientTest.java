package sk.upjs.ics.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.AlbumMatch;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class JamendoClientTest {
    private HttpServer server;
    private JamendoClient dao;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        dao = new JamendoClient("test-client", URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort() + "/tracks/"));
    }

    @AfterEach
    void tearDown() {
        if (server != null) server.stop(0);
    }

    private void respond(int status, String body) {
        respond(status, body, query -> true);
    }

    private void respond(int status, String body, Predicate<String> expected) {
        addResponse("/tracks/", status, body, expected);
        server.start();
    }

    private void addResponse(String path, int status, String body, Predicate<String> expected) {
        server.createContext(path, exchange -> {
            String query = exchange.getRequestURI().getRawQuery();
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            try (exchange) {
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
                exchange.sendResponseHeaders(expected.test(query) ? status : 400, data.length);
                exchange.getResponseBody().write(data);
            }
        });
    }

    @Test
    void searchesAlbumNamesAndOpensTracksById() throws Exception {
        addResponse("/albums/", 200, """
                {"headers":{"code":0},"results":[{"id":"52","name":"My LP","artist_name":"Band"}]}
                """, q -> q.contains("namesearch=my+lp"));
        respond(200, """
                {"headers":{"code":0},"results":[{"id":"7","album_id":"52","name":"Opening"}]}
                """, q -> q.contains("album_id=52"));
        AlbumMatch album = dao.searchAlbums("my lp").getFirst();
        assertEquals("Band", album.artist());
        assertEquals("Opening", dao.albumTracks(album.jamendoId()).getFirst().name());
    }

    @Test
    void testSearchAndMapping() throws Exception {
        respond(200, """
                {"headers":{"code":0},"results":[
                  {"id":"123","name":"Song","duration":90,"artist_id":"456",
                   "artist_name":"Artist","album_id":"0","audio":"https://example.com/song.mp3"},
                  {"id":"124","name":"Album song","duration":120,"artist_id":"456",
                   "artist_name":"Artist","album_id":"789","album_name":"Album"}
                ]}
                """, q -> q.contains("search=indie+rock") && q.contains("client_id=test-client"));
        List<JamendoTrack> tracks = dao.search("indie rock");
        assertEquals(2, tracks.size());
        assertEquals(123L, tracks.get(0).id());
        assertEquals("Song", tracks.get(0).name());
        assertEquals(456L, tracks.get(0).artistId());
        assertEquals(90, tracks.get(0).duration());
        assertEquals("https://example.com/song.mp3", tracks.get(0).audio());
        assertNull(tracks.get(0).albumId());
        assertEquals(789L, tracks.get(1).albumId().longValue());
    }

    @Test
    void testSearchByGenreAndMoodWithoutQuery() throws Exception {
        respond(200, "{\"headers\":{\"code\":0},\"results\":[]}",
                q -> q.contains("tags=rock+happy") && !q.contains("search="));
        assertTrue(dao.search("", List.of("rock", "happy")).isEmpty());
    }

    @Test
    void discoversPagesAndReadsMusicInfo() throws Exception {
        respond(200, """
                {"headers":{"code":0},"results":[{"id":"7","name":"Song","artist_id":"12",
                 "artist_name":"Band","audio":"https://example.com/audio.mp3",
                 "musicinfo":{"tags":{"genres":["rock","indie"],"vartags":["happy"],"instruments":["guitar"]}}}]}
                """, q -> q.contains("include=musicinfo") && !q.contains("artist_id=")
                        && (q.contains("offset=100") && q.contains("limit=100")
                            && q.contains("order=popularity_week_desc") && !q.contains("tags=")
                        || q.contains("offset=0") && q.contains("limit=20")
                            && q.contains("tags=rock") && q.contains("boost=popularity_week")));
        JamendoTrack track = dao.discover(null, 100, 100).getFirst();
        assertEquals(List.of("rock", "indie"), track.genres());
        assertEquals(List.of("happy"), track.moodTags());
        dao.discover("rock", 0, 20);
        assertThrows(IllegalArgumentException.class, () -> dao.discover(null, -1, 20));
    }

    @Test
    void testHttpError() {
        respond(503, "Unavailable");
        IOException error = assertThrows(IOException.class, () -> dao.search("rock"));
        assertTrue(error.getMessage().contains("503"));
    }

    @Test
    void testApiError() {
        respond(200, """
                {"headers":{"code":1,"error_message":"Invalid client"},"results":[]}
                """);
        IOException error = assertThrows(IOException.class, () -> dao.search("rock"));
        assertTrue(error.getMessage().contains("Invalid client"));
    }
}
