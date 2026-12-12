package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.DAO.JamendoDAO;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.model.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.*;

class SearchServiceTest extends ServiceTestBase {
    private SearchService service(JamendoDAO jamendo) {
        return new SearchService(factory.getSongDAO(), factory.getArtistDAO(), factory.getAlbumDAO(), jamendo);
    }
    private JamendoTrack track(String title) {
        return new JamendoTrack(ThreadLocalRandom.current().nextLong(1_000_000_000_000L, Long.MAX_VALUE),
                title, 90, ThreadLocalRandom.current().nextLong(1_000_000_000_000L, Long.MAX_VALUE),
                "External artist", null, null, null, null, "https://example.com/audio.mp3", null, null);
    }

    @Test void mergesLocalAndRemoteWithoutDuplicates() throws Exception {
        String query = uniqueName();
        JamendoTrack saved = track(query);
        JamendoTrack fresh = track(query);
        long songId = factory.getMusicService().importTrack(saved);
        SearchService.Results result = service(q -> List.of(saved, fresh, fresh)).search(query);
        assertFalse(result.jamendoUnavailable());
        assertEquals(2, result.tracks().size());
        assertEquals(songId, result.tracks().getFirst().songId().longValue());
        assertEquals(saved.id(), result.tracks().getFirst().jamendoId().longValue());
        assertNull(result.tracks().get(1).songId());
        assertEquals(fresh.id(), result.tracks().get(1).jamendoId().longValue());
    }

    @Test void localResultsSurviveApiFailure() throws Exception {
        User musician = newMusician();
        Song song = newSong(musician, newArtist(musician), true);
        SearchService.Results result = service(q -> { throw new IOException("Offline"); }).search(song.getTitle());
        assertTrue(result.jamendoUnavailable());
        assertEquals(List.of(song.getId()), result.tracks().stream().map(SearchResult::songId).toList());
    }

    @Test void localResultsSurviveMissingApiKey() throws Exception {
        User musician = newMusician();
        Song song = newSong(musician, newArtist(musician), true);
        SearchService.Results result = service(q -> { throw new IllegalStateException("No client ID"); }).search(song.getTitle());
        assertTrue(result.jamendoUnavailable());
        assertEquals(song.getId(), result.tracks().getFirst().songId());
    }

    @Test void searchesByArtistAndExcludesPrivateSongs() throws Exception {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Song visible = newSong(musician, artist, true);
        newSong(musician, artist, false);
        SearchService.Results result = service(q -> List.of()).search(artist.getName());
        assertEquals(1, result.tracks().size());
        assertEquals(visible.getId(), result.tracks().getFirst().songId());
        assertEquals(artist.getName(), result.tracks().getFirst().artist());
    }

    @Test void filtersByBothGenreAndMood() throws Exception {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Genre rock = factory.getGenreDAO().findByName("Rock");
        Mood happy = factory.getMoodDAO().findByName("Happy");
        Mood sad = factory.getMoodDAO().findByName("Sad");
        Song matching = newSong(musician, artist, true);
        matching.setGenreId(rock.getId());
        matching.setMoodId(happy.getId());
        factory.getSongDAO().update(matching);
        Song wrongMood = newSong(musician, artist, true);
        wrongMood.setGenreId(rock.getId());
        wrongMood.setMoodId(sad.getId());
        factory.getSongDAO().update(wrongMood);
        Song hidden = newSong(musician, artist, false);
        hidden.setGenreId(rock.getId());
        hidden.setMoodId(happy.getId());
        factory.getSongDAO().update(hidden);
        JamendoDAO fake = new JamendoDAO() {
            @Override public List<JamendoTrack> search(String query) { return List.of(); }
            @Override public List<JamendoTrack> search(String query, List<String> tags) {
                assertEquals(List.of("rock", "happy"), tags);
                return List.of();
            }
        };
        SearchService.Results result = service(fake).search(artist.getName(), rock, happy);
        assertFalse(result.jamendoUnavailable());
        assertEquals(List.of(matching.getId()), result.tracks().stream().map(SearchResult::songId).toList());
    }

    @Test void blankQueryDoesNotCallApi() throws Exception {
        SearchService service = service(q -> { fail("API should not be called"); return List.of(); });
        assertTrue(service.search("  ").tracks().isEmpty());
        assertTrue(service.search(null).tracks().isEmpty());
    }

    @Test void joinedSearchUsesAlbumArtAndSupportsTracksWithoutAlbums() throws Exception {
        User musician = newMusician();
        Artist artist = newArtist(musician);
        Album album = factory.getAlbumService().createAlbum(musician.getId(), artist.getId(),
                uniqueName(), null, "https://example.com/art.jpg");
        Song first = newSong(musician, artist, true);
        first.setAlbumId(album.getId());
        factory.getSongDAO().update(first);
        Song second = newSong(musician, artist, true);
        var search = service(query -> List.of());
        var row = search.search(album.getTitle()).tracks().getFirst();
        assertEquals(artist.getName(), row.artist());
        assertEquals(album.getTitle(), row.album());
        assertEquals(album.getCoverUrl(), row.coverUrl());
        assertNull(search.search(second.getTitle()).tracks().getFirst().album());
        assertEquals(List.of(second.getId(), first.getId()), search.describeAll(List.of(second, first))
                .stream().map(SearchResult::songId).toList());
    }

    @Test void remoteSearchCannotReintroducePrivateTracks() throws Exception {
        var hidden = track(uniqueName());
        var visible = track(uniqueName());
        long id = factory.getMusicService().importTrack(hidden);
        Song song = factory.getSongDAO().findById(id);
        song.setPublic(false);
        factory.getSongDAO().update(song);
        var results = service(query -> List.of(hidden, visible, visible)).search(uniqueName());
        assertEquals(List.of(visible.id()), results.tracks().stream().map(SearchResult::jamendoId).toList());
    }
}
