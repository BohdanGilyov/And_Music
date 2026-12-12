package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.DAO.JamendoDAO;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.Song;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class DiscoverOnlineTest extends ServiceTestBase {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 12);
    private static final long BASE = 8_100_000_000L;

    private static JamendoTrack track(long id, long artist, String audio) {
        return new JamendoTrack(id, "Track " + id, 100, artist, "Band " + artist, null,
                "", "", "", audio, "", "", List.of("rock"), List.of("happy"));
    }

    private static JamendoTrack track(long id, long artist) {
        return track(id, artist, "https://example.com/" + id + ".mp3");
    }

    private record Request(Long artist, String tag, int offset, int limit, boolean recent) { }

    private static final class FakeJamendo implements JamendoDAO {
        final List<Request> requests = new ArrayList<>();
        final List<JamendoTrack> extras = new ArrayList<>();
        @Override public List<JamendoTrack> search(String query) {
            throw new AssertionError("Discovery should use paged queries");
        }
        @Override public List<JamendoTrack> discover(Long artist, String tag, int offset, int limit, boolean recent) {
            requests.add(new Request(artist, tag, offset, limit, recent));
            List<JamendoTrack> result = new ArrayList<>(extras);
            long bucket = recent ? 3_000_000 : artist != null ? 1_000_000 : tag != null ? 2_000_000 : 0;
            LongStream.range(0, limit).mapToObj(i -> track(BASE + bucket + offset + i,
                    artist == null ? BASE + 5 : artist)).forEach(result::add);
            result.add(result.getFirst()); // A duplicate supplied by the API must not leak into the queue.
            result.add(track(BASE + 9_000_000, BASE + 5, ""));
            return result;
        }
    }

    @Test void newUserGetsTwentyTracksWithoutImportingAndHomeUsesTheSameSelection() throws Exception {
        long userId = newUser().getId();
        FakeJamendo api = new FakeJamendo();
        DiscoverService service = new DiscoverService(() -> api);
        var firstFive = service.getDailyTracks(userId, DAY, 5, false);
        var all = service.getDailyTracks(userId, DAY, 20, false);
        assertEquals(20, all.size());
        assertEquals(firstFive, all.subList(0, 5));
        assertTrue(all.stream().anyMatch(track -> track.remoteTrack() != null));
        for (SearchResult row : all) {
            if (row.remoteTrack() != null) assertNull(factory.getSongDAO().findByJamendoId(row.jamendoId()));
            assertTrue(row.playable());
        }
        int calls = api.requests.size();
        assertEquals(all, service.getDailyTracks(userId, DAY, 20, false));
        assertEquals(calls, api.requests.size());
        var refreshed = service.getDailyTracks(userId, DAY, 20, true);
        assertEquals(20, refreshed.size());
        assertNotEquals(all, refreshed);
        assertTrue(api.requests.size() > calls);
        assertEquals(refreshed.subList(0, 5), service.getDailyTracks(userId, DAY, 5, false));
        int refreshedCalls = api.requests.size();
        service.getDailyTracks(userId, DAY.plusDays(1), 20, false);
        assertTrue(api.requests.size() > refreshedCalls);
    }

    @Test void excludesPlayedFavoritesPrivateAndMissingFilesAndUsesTaste() throws Exception {
        var listener = newUser();
        var owner = newMusician();
        var artist = newArtist(owner);
        Song missing = newSong(owner, artist, true);
        // The helper uses a dummy path; make sure the test remains independent of the working directory.
        missing.setLocalAudioPath("missing-discover-" + listener.getId() + ".mp3");
        factory.getSongDAO().update(missing);
        JamendoTrack played = track(BASE + 8_000_001, BASE + 7);
        JamendoTrack favorite = track(BASE + 8_000_002, BASE + 7);
        JamendoTrack hidden = track(BASE + 8_000_003, BASE + 7);
        long playedId = factory.getJamendoImportDAO().save(played);
        long favoriteId = factory.getJamendoImportDAO().save(favorite);
        long hiddenId = factory.getJamendoImportDAO().save(hidden);
        DatabaseConnection.getJdbcTemplate().update("UPDATE songs SET is_public = FALSE WHERE id = ?", hiddenId);
        factory.getPlaybackHistoryService().startPlayback(listener.getId(), playedId);
        factory.getFavoriteSongService().addFavorite(listener.getId(), favoriteId);
        FakeJamendo api = new FakeJamendo();
        api.extras.addAll(List.of(played, favorite, hidden, played));
        DiscoverService service = new DiscoverService(() -> api);
        var results = service.getDailyTracks(listener.getId(), DAY, 20, false);
        assertEquals(20, results.size());
        Set<Long> external = new HashSet<>();
        for (SearchResult row : results) {
            assertNotEquals(missing.getId(), row.songId());
            if (row.jamendoId() != null) {
                assertFalse(Set.of(played.id(), favorite.id(), hidden.id(), BASE + 9_000_000).contains(row.jamendoId()));
                assertTrue(external.add(row.jamendoId()));
            }
        }
        assertTrue(api.requests.stream().anyMatch(r -> Long.valueOf(BASE + 7).equals(r.artist())));
        assertTrue(api.requests.stream().anyMatch(r -> "rock".equals(r.tag())));
        assertTrue(api.requests.stream().anyMatch(r -> "happy".equals(r.tag())));
        // An imported result played after loading the selection must no longer appear.
        SearchResult remote = results.stream().filter(r -> r.remoteTrack() != null).findFirst().orElseThrow();
        long imported = factory.getJamendoImportDAO().save(remote.remoteTrack());
        factory.getPlaybackHistoryService().startPlayback(listener.getId(), imported);
        var next = service.getDailyTracks(listener.getId(), DAY, 20, false);
        assertFalse(next.stream().anyMatch(r -> remote.jamendoId().equals(r.jamendoId())));
    }

    @Test void extraPagesAreRequestedWhenFirstPagesAreEmpty() throws Exception {
        long userId = newUser().getId();
        FakeJamendo fallback = new FakeJamendo();
        JamendoDAO api = new JamendoDAO() {
            int calls;
            @Override public List<JamendoTrack> search(String query) { return List.of(); }
            @Override public List<JamendoTrack> discover(Long artist, String tag, int offset, int limit, boolean recent) {
                return ++calls <= 2 ? List.of() : fallback.discover(artist, tag, offset, limit, recent);
            }
        };
        assertEquals(20, new DiscoverService(() -> api).getDailyTracks(userId, DAY, 20, false).size());
        assertFalse(fallback.requests.isEmpty());
    }

    @Test void offlineSelectionDoesNotPreventRetry() throws Exception {
        long userId = newUser().getId();
        FakeJamendo good = new FakeJamendo();
        JamendoDAO broken = new JamendoDAO() {
            @Override public List<JamendoTrack> search(String query) { return List.of(); }
            @Override public List<JamendoTrack> discover(Long artist, String tag, int offset, int limit, boolean recent) throws IOException {
                throw new IOException("HTTP 503");
            }
        };
        JamendoDAO[] current = {broken};
        DiscoverService service = new DiscoverService(() -> current[0]);
        var fallback = service.getDailySelection(userId, 20, false);
        assertTrue(fallback.offline());
        assertTrue(fallback.tracks().isEmpty());
        current[0] = good;
        var recovered = service.getDailySelection(userId, 20, false);
        assertFalse(recovered.offline());
        assertEquals(20, recovered.tracks().size());
    }

    @Test void missingKeyUsesPlayableLocalTracksOnly(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)
            throws Exception {
        var owner = newMusician();
        var artist = newArtist(owner);
        var listener = newUser();
        var music = java.nio.file.Files.write(dir.resolve("track.mp3"), AudioStorageServiceTest.mp3Header());
        var fresh = newSong(owner, artist, true);
        var privateSong = newSong(owner, artist, false);
        var played = newSong(owner, artist, true);
        var favorite = newSong(owner, artist, true);
        for (var song : List.of(fresh, privateSong, played, favorite)) {
            song.setLocalAudioPath(music.toString());
            factory.getSongDAO().update(song);
        }
        factory.getPlaybackHistoryService().startPlayback(listener.getId(), played.getId());
        factory.getFavoriteSongService().addFavorite(listener.getId(), favorite.getId());
        var service = new DiscoverService(() -> { throw new IllegalStateException("No key"); });
        var result = service.getDailySelection(listener.getId(), 5, false);
        assertTrue(result.offline());
        assertEquals(List.of(fresh.getId()), result.tracks().stream().map(SearchResult::songId).toList());
        assertEquals(result.tracks(), service.getDailyTracks(listener.getId(), 20, true));
    }
}
