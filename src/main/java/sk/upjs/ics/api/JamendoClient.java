package sk.upjs.ics.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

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

public class JamendoClient {

    private static final String BASE_URL =
            "https://api.jamendo.com/v3.0/tracks/";

    private final String clientId;

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    public JamendoClient() {
        clientId = System.getenv("JAMENDO_CLIENT_ID");

        if (clientId == null || clientId.isBlank()) {
            throw new IllegalStateException(
                    "JAMENDO_CLIENT_ID is not configured"
            );
        }
    }

    public List<JamendoTrack> search(String query)
            throws IOException, InterruptedException {

        String encodedQuery = URLEncoder.encode(
                query, StandardCharsets.UTF_8
        );

        String url = BASE_URL
                + "?client_id=" + URLEncoder.encode(
                clientId, StandardCharsets.UTF_8)
                + "&format=json"
                + "&limit=20"
                + "&audioformat=mp32"
                + "&search=" + encodedQuery;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Jamendo HTTP error: "
                            + response.statusCode()
            );
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode headers = root.path("headers");

        if (headers.path("code").asInt(-1) != 0) {
            throw new IOException(
                    "Jamendo API error: "
                            + headers.path("error_message").asText()
            );
        }

        JsonNode results = root.path("results");

        if (!results.isArray()) {
            throw new IOException("Invalid Jamendo response");
        }

        List<JamendoTrack> tracks = new ArrayList<>();

        for (JsonNode node : results) {

            String albumIdValue =
                    node.path("album_id").asText("");

            Long albumId =
                    albumIdValue.isBlank()
                            || albumIdValue.equals("0")
                            ? null
                            : Long.parseLong(albumIdValue);

            JamendoTrack track = new JamendoTrack(
                    node.path("id").asLong(),
                    node.path("name").asText(),
                    node.path("duration").asInt(),

                    node.path("artist_id").asLong(),
                    node.path("artist_name").asText(),

                    albumId,
                    node.path("album_name").asText(),

                    node.path("image").asText(),
                    node.path("album_image").asText(),
                    node.path("audio").asText(),
                    node.path("license_ccurl").asText(),
                    node.path("shareurl").asText()
            );

            tracks.add(track);
        }

        return tracks;
    }
}