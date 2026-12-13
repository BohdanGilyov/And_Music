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

import static org.junit.jupiter.api.Assertions.*;

class DiscoverOnlineTest extends ServiceTestBase {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 12);
    private static final long BASE = 8_100_000_000L;

    private static JamendoTrack track(long id, long artist, String audio) {
        return taggedTrack(id, artist, audio, "rock");
    }

    private static JamendoTrack taggedTrack(long id, long artist, String audio, String genre) {
        return new JamendoTrack(id, "Track " + id, 100, artist, "Band " + artist, null,
                "", "", "", audio, "", "", List.of(genre), List.of("happy"));
    }

    private static JamendoTrack track(long id, long artist) {
        return track(id, artist, "https://example.com/" + id + ".mp3");
    }

    private record Request(String tag, int offset, int limit) { }

    private static final class FakeJamendo implements JamendoDAO {
        final List<Request> requests = new ArrayList<>();
        final List<JamendoTrack> extras = new ArrayList<>();
        @Override public List<JamendoTrack> search(String query) {
            throw new AssertionError("Discovery should use paged queries");
        }
        @Override public List<JamendoTrack> discover(String tag, int offset, int limit) {
            requests.add(new Request(tag, offset, limit));
            List<JamendoTrack> result = new ArrayList<>(extras);
            for (int i = 0; i < limit; i++) {
                long id = BASE + offset + i;
                result.add(taggedTrack(id, BASE + 5, "https://example.com/" + id + ".mp3",
                        tag == null ? "rock" : tag));
            }
            result.add(result.getFirst()); // A duplicate supplied by the API must not leak into the queue.
            result.add(track(BASE + 9_000_000, BASE + 5, ""));
            return result;
        }
    }

    @Test void newUserGetsTwentyTracksWithoutImportingAndHomeUsesTheSameSelection() throws Exception {
        long userId = newUser().getId();
        FakeJamendo api = new FakeJamendo();
        DiscoverService service = new DiscoverService(() -> api);
        var firstFive = service.getDailySelection(userId, DAY, 5, false).tracks();
        var all = service.getDailySelection(userId, DAY, 20, false).tracks();
        assertEquals(20, all.size());
        assertEquals(firstFive, all.subList(0, 5));
        assertTrue(all.stream().anyMatch(track -> track.remoteTrack() != null));
        for (SearchResult row : all) {
            if (row.remoteTrack() != null) assertNull(factory.getSongDAO().findByJamendoId(row.jamendoId()));
            assertTrue(row.playable());
        }
        assertEquals(List.of(new Request(null, 0, 100)), api.requests);
        int calls = api.requests.size();
        assertEquals(all, service.getDailySelection(userId, DAY, 20, false).tracks());
        assertEquals(calls, api.requests.size());
        var refreshed = service.getDailySelection(userId, DAY, 20, true).tracks();
        assertEquals(20, refreshed.size());
        assertNotEquals(all, refreshed);
        assertEquals(new Request(null, 100, 100), api.requests.getLast());
        assertEquals(refreshed.subList(0, 5), service.getDailySelection(userId, DAY, 5, false).tracks());
        int refreshedCalls = api.requests.size();
        var tomorrow = service.getDailySelection(userId, DAY.plusDays(1), 20, false).tracks();
        assertNotEquals(all, tomorrow);
        assertEquals(new Request(null, 0, 100), api.requests.getLast());
        assertTrue(api.requests.size() > refreshedCalls);
    }

    @Test void excludesPlayedFavoritesPrivateAndMissingFilesAndUsesOnlyFavoriteGenre() throws Exception {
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
        var results = service.getDailySelection(listener.getId(), DAY, 20, false).tracks();
        assertEquals(20, results.size());
        Set<Long> external = new HashSet<>();
        for (SearchResult row : results) {
            assertNotEquals(missing.getId(), row.songId());
            if (row.jamendoId() != null) {
                assertFalse(Set.of(played.id(), favorite.id(), hidden.id(), BASE + 9_000_000).contains(row.jamendoId()));
                assertTrue(external.add(row.jamendoId()));
            }
        }
        assertEquals(List.of(new Request("rock", 0, 100)), api.requests);
        // An imported result played after loading the selection must no longer appear.
        SearchResult remote = results.stream().filter(r -> r.remoteTrack() != null).findFirst().orElseThrow();
        long imported = factory.getJamendoImportDAO().save(remote.remoteTrack());
        factory.getPlaybackHistoryService().startPlayback(listener.getId(), imported);
        var next = service.getDailySelection(listener.getId(), DAY, 20, false).tracks();
        assertFalse(next.stream().anyMatch(r -> remote.jamendoId().equals(r.jamendoId())));
        assertEquals(20, next.size());
        assertEquals(1, api.requests.size());
    }

    @Test void mostFrequentGenreWinsAndNewestBreaksATie() {
        var owner = newMusician();
        var artist = newArtist(owner);
        long userId = newUser().getId();
        var rock = factory.getGenreDAO().findByName("Rock").getId();
        var hipHop = factory.getGenreDAO().findByName("Hip Hop").getId();
        FakeJamendo api = new FakeJamendo();
        var service = new DiscoverService(() -> api);
        for (Long genre : List.of(rock, rock, hipHop, hipHop)) {
            var song = newSong(owner, artist, true);
            song.setGenreId(genre);
            factory.getSongDAO().update(song);
            factory.getFavoriteSongService().addFavorite(userId, song.getId());
            service.getDailySelection(userId, DAY, 5, false);
        }
        // Rock stays ahead 2:1, then the newest favorite wins 2:2.
        assertEquals(List.of(new Request("rock", 0, 100), new Request("hiphop", 0, 100)), api.requests);
        service.getDailySelection(newUser().getId(), DAY, 5, false);
        assertEquals(new Request(null, 0, 100), api.requests.getLast());
    }

    @Test void shortPageDoesNotIncludeDuplicatesOrUnavailableTracks() throws Exception {
        long userId = newUser().getId();
        var played = track(BASE + 1, BASE + 7);
        var fresh = track(BASE + 2, BASE + 7);
        var hidden = track(BASE + 3, BASE + 7);
        var hiddenId = factory.getJamendoImportDAO().save(hidden);
        DatabaseConnection.getJdbcTemplate().update("UPDATE songs SET is_public = FALSE WHERE id = ?", hiddenId);
        factory.getPlaybackHistoryService().startPlayback(userId, factory.getJamendoImportDAO().save(played));
        JamendoDAO api = new JamendoDAO() {
            @Override public List<JamendoTrack> search(String query) { return List.of(); }
            @Override public List<JamendoTrack> discover(String tag, int offset, int limit) {
                assertNull(tag); // History alone does not choose the genre.
                return List.of(played, fresh, hidden, fresh, track(BASE + 4, BASE + 7, ""));
            }
        };
        var service = new DiscoverService(() -> api);
        var result = service.getDailySelection(userId, DAY, 20, false);
        assertEquals(List.of(SearchResult.remote(fresh)), result.tracks());
        long imported = factory.getJamendoImportDAO().save(fresh);
        factory.getPlaybackHistoryService().startPlayback(userId, imported);
        assertTrue(service.getDailySelection(userId, DAY, 20, false).tracks().isEmpty());
    }

    @Test void cachedPageRechecksFavoritesAndRejectsConflictingGenreTags() throws Exception {
        long userId = newUser().getId();
        var favorite = track(BASE + 10, BASE + 7);
        var fresh = track(BASE + 11, BASE + 7);
        var jazz = taggedTrack(BASE + 12, BASE + 7, "https://example.com/jazz.mp3", "jazz");
        factory.getFavoriteSongService().addFavorite(userId, factory.getJamendoImportDAO().save(favorite));
        JamendoDAO api = new JamendoDAO() {
            @Override public List<JamendoTrack> search(String query) { return List.of(); }
            @Override public List<JamendoTrack> discover(String tag, int offset, int limit) {
                assertEquals("rock", tag);
                return List.of(favorite, fresh, jazz);
            }
        };
        var service = new DiscoverService(() -> api);
        assertEquals(List.of(SearchResult.remote(fresh)), service.getDailySelection(userId, DAY, 20, false).tracks());
        factory.getFavoriteSongService().addFavorite(userId, factory.getJamendoImportDAO().save(fresh));
        assertTrue(service.getDailySelection(userId, DAY, 20, false).tracks().isEmpty());
    }

    @Test void endOfCatalogWrapsWithoutDroppingTheLastNonemptyPage() {
        long userId = newUser().getId();
        FakeJamendo full = new FakeJamendo();
        JamendoDAO api = new JamendoDAO() {
            @Override public List<JamendoTrack> search(String query) { return List.of(); }
            @Override public List<JamendoTrack> discover(String tag, int offset, int limit) {
                return offset == 0 ? full.discover(tag, offset, limit) : List.of();
            }
        };
        var service = new DiscoverService(() -> api);
        assertEquals(20, service.getDailySelection(userId, DAY, 20, false).tracks().size());
        assertEquals(20, service.getDailySelection(userId, DAY, 20, true).tracks().size());
        assertEquals(20, service.getDailySelection(userId, DAY, 20, true).tracks().size());
        assertEquals(2, full.requests.size());
    }

    @Test void offlineSelectionDoesNotPreventRetry() throws Exception {
        long userId = newUser().getId();
        FakeJamendo good = new FakeJamendo();
        JamendoDAO broken = new JamendoDAO() {
            @Override public List<JamendoTrack> search(String query) { return List.of(); }
            @Override public List<JamendoTrack> discover(String tag, int offset, int limit) throws IOException {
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
        assertEquals(result.tracks(), service.getDailySelection(listener.getId(), 20, true).tracks());
    }
}
