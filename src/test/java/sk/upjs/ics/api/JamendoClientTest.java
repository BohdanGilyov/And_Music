package sk.upjs.ics.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.ics.DAO.JamendoDAO;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class JamendoClientTest {
    private HttpServer server;
    private JamendoDAO dao;
    private final AtomicReference<String> requestQuery = new AtomicReference<>();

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
        server.createContext("/tracks/", exchange -> {
            requestQuery.set(exchange.getRequestURI().getRawQuery());
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            try (exchange) {
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
                exchange.sendResponseHeaders(status, data.length);
                exchange.getResponseBody().write(data);
            }
        });
        server.start();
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
                """);
        List<JamendoTrack> tracks = dao.search("indie rock");
        assertEquals(2, tracks.size());
        assertEquals(123L, tracks.get(0).id());
        assertEquals("Song", tracks.get(0).name());
        assertEquals(456L, tracks.get(0).artistId());
        assertEquals(90, tracks.get(0).duration());
        assertEquals("https://example.com/song.mp3", tracks.get(0).audio());
        assertNull(tracks.get(0).albumId());
        assertEquals(789L, tracks.get(1).albumId().longValue());
        assertTrue(requestQuery.get().contains("search=indie+rock"));
        assertTrue(requestQuery.get().contains("client_id=test-client"));
    }

    @Test
    void testSearchByGenreAndMoodWithoutQuery() throws Exception {
        respond(200, "{\"headers\":{\"code\":0},\"results\":[]}");
        assertTrue(dao.search("", List.of("rock", "happy")).isEmpty());
        assertTrue(requestQuery.get().contains("tags=rock+happy"));
        assertFalse(requestQuery.get().contains("search="));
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
