package sk.upjs.ics.service;

import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.FavoriteSongDAO;
import sk.upjs.ics.DAO.PlaybackHistoryDAO;
import sk.upjs.ics.DAO.SongDAO;
import sk.upjs.ics.model.PlaybackHistory;
import sk.upjs.ics.model.Song;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class RecommendationService {
    private final SongDAO songDAO = Factory.INSTANCE.getSongDAO();
    private final FavoriteSongDAO favoriteDAO = Factory.INSTANCE.getFavoriteSongDAO();
    private final PlaybackHistoryDAO historyDAO = Factory.INSTANCE.getPlaybackHistoryDAO();
    private final UserService userService = Factory.INSTANCE.getUserService();

    public List<Song> getRecommendations(long userId, int limit) {
        return rank(userId, limit, null, PlaybackService::hasAudio);
    }

    // A non-null day means daily discovery: exclude every already played song.
    List<Song> rank(long userId, int limit, LocalDate day) {
        return rank(userId, limit, day, song -> true);
    }

    List<Song> rank(long userId, int limit, LocalDate day, java.util.function.Predicate<Song> playable) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("Limit must be between 1 and 100.");
        }
        userService.requireActiveUser(userId);
        List<Song> catalog = songDAO.findAllPublic();
        Map<Long, Song> publicSongs = new HashMap<>();
        for (Song song : catalog) publicSongs.put(song.getId(), song);

        Set<Long> favoriteIds = new HashSet<>();
        Set<Long> playedIds = new HashSet<>();
        Preferences preferences = new Preferences();

        for (Song song : favoriteDAO.findByUserId(userId)) {
            if (favoriteIds.add(song.getId()) && publicSongs.containsKey(song.getId())) {
                preferences.add(song, 2);
            }
        }
        for (PlaybackHistory entry : historyDAO.findByUserId(userId)) {
            // Count each track once, not once for every replay.
            if (playedIds.add(entry.getSongId())) {
                Song song = publicSongs.get(entry.getSongId());
                if (song != null) preferences.add(song, 1);
            }
        }

        List<Song> candidates = new ArrayList<>();
        for (Song song : catalog) {
            if (!favoriteIds.contains(song.getId())
                    && (day == null || !playedIds.contains(song.getId()))) {
                candidates.add(song);
            }
        }
        // Deterministic base order. For Discover, shuffle equal-score tracks by day.
        candidates.sort(Comparator.comparing(Song::getId));
        if (day != null) {
            long seed = userId ^ Long.rotateLeft(day.toEpochDay(), 32);
            Collections.shuffle(candidates, new Random(seed));
        }
        // List.sort is stable: equal scores retain their base/shuffled order.
        candidates.sort(Comparator.comparingLong(preferences::score).reversed());
        return candidates.stream().filter(playable).limit(limit).toList();
    }

    private static class Preferences {
        private final Map<Long, Long> artists = new HashMap<>();
        private final Map<Long, Long> genres = new HashMap<>();
        private final Map<Long, Long> moods = new HashMap<>();
        private final Map<Long, Long> albums = new HashMap<>();

        void add(Song song, long weight) {
            add(artists, song.getArtistId(), weight);
            add(genres, song.getGenreId(), weight);
            add(moods, song.getMoodId(), weight);
            add(albums, song.getAlbumId(), weight);
        }

        private void add(Map<Long, Long> values, Long id, long weight) {
            if (id != null) values.merge(id, weight, Long::sum);
        }

        private long count(Map<Long, Long> values, Long id) {
            return id == null ? 0 : values.getOrDefault(id, 0L);
        }

        long score(Song song) {
            return 5 * count(artists, song.getArtistId())
                    + 4 * count(genres, song.getGenreId())
                    + 3 * count(moods, song.getMoodId())
                    + 2 * count(albums, song.getAlbumId());
        }
    }
}
