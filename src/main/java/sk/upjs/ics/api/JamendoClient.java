package sk.upjs.ics.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import sk.upjs.ics.model.AlbumMatch;
import sk.upjs.ics.DAO.JamendoDAO;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class JamendoClient implements JamendoDAO {
    private static final URI BASE_URL = URI.create("https://api.jamendo.com/v3.0/tracks/");
    // Catalog requests run directly in the UI. Fall back to local results on a slow connection.
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
    private final String clientId;
    private final URI endpoint;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(REQUEST_TIMEOUT).build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JamendoClient() {
        this(System.getenv("JAMENDO_CLIENT_ID"), BASE_URL);
    }

    // Package-private constructor allows a local HTTP server in tests.
    JamendoClient(String clientId, URI endpoint) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalStateException("JAMENDO_CLIENT_ID is not configured");
        }
        this.clientId = clientId;
        this.endpoint = endpoint;
    }

    @Override
    public List<JamendoTrack> search(String query) throws IOException, InterruptedException {
        return search(query, List.of());
    }

    @Override
    public List<JamendoTrack> search(String query, List<String> tags) throws IOException, InterruptedException {
        String url = url(endpoint, 20) + "&audioformat=mp32&include=musicinfo&type=single+albumtrack";
        if (query != null && !query.isBlank()) {
            url += "&search=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
        }
        if (!tags.isEmpty()) {
            // Jamendo uses + between tags for AND. Encode each tag separately.
            url += "&tags=" + String.join("+", tags.stream()
                    .map(tag -> URLEncoder.encode(tag, StandardCharsets.UTF_8)).toList());
        }

        return tracks(request(url));
    }

    @Override
    public List<JamendoTrack> discover(Long artistId, String tag, int offset, int limit, boolean recent)
            throws IOException, InterruptedException {
        if (offset < 0 || limit < 1 || limit > 200) throw new IllegalArgumentException("Invalid discovery page.");
        String url = url(endpoint, limit) + "&audioformat=mp32&include=musicinfo&type=single+albumtrack&offset=" + offset;
        if (artistId != null) url += "&artist_id=" + artistId;
        if (tag != null && !tag.isBlank()) {
            url += "&tags=" + URLEncoder.encode(tag, StandardCharsets.UTF_8) + "&boost=popularity_week";
        } else {
            url += "&order=" + (recent ? "releasedate_desc" : "popularity_week_desc");
        }
        return tracks(request(url));
    }

    private String url(URI resource, int limit) {
        return resource + "?client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
                + "&format=json&limit=" + limit;
    }

    public List<AlbumMatch> searchAlbums(String title) throws IOException, InterruptedException {
        String url = url(endpoint.resolve("../albums/"), 20)
                + "&namesearch=" + URLEncoder.encode(title, StandardCharsets.UTF_8);
        List<AlbumMatch> albums = new ArrayList<>();
        for (JsonNode node : request(url)) {
            long id = node.path("id").asLong();
            if (id > 0) albums.add(new AlbumMatch(null, id, node.path("name").asText(),
                    node.path("artist_name").asText()));
        }
        return albums;
    }

    public List<JamendoTrack> albumTracks(long albumId) throws IOException, InterruptedException {
        String url = url(endpoint, 200) + "&album_id=" + albumId + "&order=id&audioformat=mp32&include=musicinfo";
        List<JamendoTrack> album = new ArrayList<>();
        List<JamendoTrack> page;
        do {
            page = tracks(request(url + "&offset=" + album.size()));
            album.addAll(page);
        } while (page.size() == 200);
        return album;
    }

    private JsonNode request(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url)).timeout(REQUEST_TIMEOUT).GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Jamendo HTTP error: " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        if (root == null) {
            throw new IOException("Invalid Jamendo response");
        }
        JsonNode headers = root.path("headers");
        if (headers.path("code").asInt(-1) != 0) {
            throw new IOException("Jamendo API error: " + headers.path("error_message").asText());
        }
        JsonNode results = root.path("results");
        if (!results.isArray()) {
            throw new IOException("Invalid Jamendo response");
        }

        return results;
    }

    private List<String> tags(JsonNode values) {
        List<String> tags = new ArrayList<>();
        if (values.isArray()) for (JsonNode value : values) {
            if (value.isTextual() && !value.asText().isBlank()) tags.add(value.asText());
        }
        return tags;
    }

    private List<JamendoTrack> tracks(JsonNode results) throws IOException {
        List<JamendoTrack> tracks = new ArrayList<>();
        for (JsonNode node : results) {
            String albumIdValue = node.path("album_id").asText("");
            Long albumId;
            try {
                albumId = albumIdValue.isBlank() || albumIdValue.equals("0")
                        ? null : Long.parseLong(albumIdValue);
            } catch (NumberFormatException e) {
                throw new IOException("Invalid Jamendo album ID", e);
            }
            JsonNode musicTags = node.path("musicinfo").path("tags");
            tracks.add(new JamendoTrack(
                    node.path("id").asLong(), node.path("name").asText(),
                    node.path("duration").asInt(), node.path("artist_id").asLong(),
                    node.path("artist_name").asText(), albumId,
                    node.path("album_name").asText(), node.path("image").asText(),
                    node.path("album_image").asText(), node.path("audio").asText(),
                    node.path("license_ccurl").asText(), node.path("shareurl").asText(),
                    tags(musicTags.path("genres")), tags(musicTags.path("vartags"))));
        }
        return tracks;
    }
}
