package sk.upjs.ics.service;

import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.JamendoDAO;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.api.MusicTags;
import sk.upjs.ics.model.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/** A shared, session-local daily selection for Home and Discover. No catalog imports here. */
public class DiscoverService {
    private static final int DAILY_SIZE = 20;
    private static final int PAGE_SIZE = 60;
    private static final int PAGE_COUNT = 80;
    private final RecommendationService recommendations = Factory.INSTANCE.getRecommendationService();
    private final Supplier<JamendoDAO> jamendo;
    private final Map<Long, DailyState> states = new ConcurrentHashMap<>();

    public DiscoverService() { this(Factory.INSTANCE::getJamendoDAO); }

    // Allows service tests to use a deterministic Jamendo provider without network access.
    DiscoverService(Supplier<JamendoDAO> jamendo) { this.jamendo = Objects.requireNonNull(jamendo); }

    // The existing local ranking remains available to other callers and tests.
    public List<Song> getDailySongs(long userId, int limit) {
        return getDailySongs(userId, LocalDate.now(), limit);
    }

    public List<Song> getDailySongs(long userId, LocalDate day, int limit) {
        return recommendations.rank(userId, limit, Objects.requireNonNull(day, "day"));
    }

    public record Selection(List<SearchResult> tracks, boolean offline) { }

    public Selection getDailySelection(long userId, int limit, boolean refresh) throws InterruptedException {
        return select(userId, LocalDate.now(), limit, refresh);
    }

    public List<SearchResult> getDailyTracks(long userId, int limit, boolean refresh) throws InterruptedException {
        return getDailySelection(userId, limit, refresh).tracks();
    }

    List<SearchResult> getDailyTracks(long userId, LocalDate day, int limit, boolean refresh)
            throws InterruptedException {
        return select(userId, day, limit, refresh).tracks();
    }

    private Selection select(long userId, LocalDate day, int limit, boolean refresh) throws InterruptedException {
        Objects.requireNonNull(day, "day");
        if (limit < 1 || limit > DAILY_SIZE) throw new IllegalArgumentException("Limit must be between 1 and 20.");
        Factory.INSTANCE.getUserService().requireActiveUser(userId);
        DailyState state = states.computeIfAbsent(userId, ignored -> new DailyState());
        state.lock.lockInterruptibly();
        try {
            Snapshot snapshot = new Snapshot(userId);
            boolean sameDay = day.equals(state.day);
            if (!sameDay || refresh || state.tracks.stream().anyMatch(track -> !snapshot.allowed(track))) {
                int generation = sameDay ? state.generation + (refresh ? 1 : 0) : 0;
                List<SearchResult> previous = sameDay && refresh ? state.tracks : List.of();
                List<SearchResult> next;
                try {
                    next = build(userId, day, generation, snapshot, previous);
                } catch (IOException unavailable) {
                    checkInterrupted();
                    // Do not cache a failed request for the whole day. Retry on the next load.
                    state.day = null;
                    var local = recommendations.rank(userId, limit, day,
                            song -> hasText(song.getLocalAudioPath()) && snapshot.allowedLocal(song));
                    return new Selection(Factory.INSTANCE.getSearchService().describeAll(local), true);
                }
                checkInterrupted();
                state.day = day;
                state.generation = generation;
                state.tracks = next;
            }
            return new Selection(List.copyOf(state.tracks.subList(0, Math.min(limit, state.tracks.size()))), false);
        } finally {
            state.lock.unlock();
        }
    }

    private List<SearchResult> build(long userId, LocalDate day, int generation, Snapshot snapshot,
                                     List<SearchResult> previous) throws IOException, InterruptedException {
        long seed = userId ^ Long.rotateLeft(day.toEpochDay(), 32);
        Random random = new Random(seed + generation);
        int popularPage = (int) Math.floorMod(Math.floorMod(seed, 5L) + generation, PAGE_COUNT);
        int offset = popularPage * PAGE_SIZE;
        int personalOffset = (generation % PAGE_COUNT) * PAGE_SIZE;
        int recentOffset = (int) Math.floorMod(seed + generation * 11L, PAGE_COUNT) * PAGE_SIZE;
        JamendoDAO provider;
        try {
            provider = jamendo.get();
        } catch (IllegalStateException missingClientId) {
            throw new IOException("Jamendo is not configured", missingClientId);
        }
        var candidates = recommendations.rank(userId, 100, day, snapshot::allowedLocal);
        List<SearchResult> local = Factory.INSTANCE.getSearchService().describeAll(candidates);

        List<List<SearchResult>> personalPools = new ArrayList<>();
        Long artist = snapshot.topArtist();
        if (artist != null) personalPools.add(snapshot.remote(provider.discover(artist, null, personalOffset, PAGE_SIZE, false)));
        personalPools.add(local);
        String genre = snapshot.topTag(true);
        String mood = snapshot.topTag(false);
        if (genre != null) personalPools.add(snapshot.remote(provider.discover(null, genre, personalOffset, PAGE_SIZE, false)));
        if (mood != null && !mood.equals(genre)) personalPools.add(snapshot.remote(provider.discover(null, mood, personalOffset, PAGE_SIZE, false)));
        List<SearchResult> personal = interleave(personalPools);
        List<SearchResult> popular = snapshot.remote(provider.discover(null, null, offset, PAGE_SIZE, false));
        List<SearchResult> exploration = snapshot.remote(provider.discover(null, null, recentOffset, PAGE_SIZE, true));
        Collections.shuffle(exploration, random);

        Set<String> oldKeys = new HashSet<>();
        previous.forEach(track -> oldKeys.add(key(track)));
        LinkedHashMap<String, SearchResult> selected = new LinkedHashMap<>();
        take(selected, personal, 10, oldKeys);
        take(selected, popular, Math.min(DAILY_SIZE, selected.size() + 6), oldKeys);
        take(selected, exploration, Math.min(DAILY_SIZE, selected.size() + 4), oldKeys);
        take(selected, personal, DAILY_SIZE, oldKeys);
        take(selected, popular, DAILY_SIZE, oldKeys);
        take(selected, exploration, DAILY_SIZE, oldKeys);
        // A heavily used account may already have listened to an entire page.
        for (int extra = 1; selected.size() < DAILY_SIZE && extra <= 3; extra++) {
            checkInterrupted();
            int page = (popularPage + extra) % PAGE_COUNT;
            List<SearchResult> more = snapshot.remote(provider.discover(null, null, page * PAGE_SIZE, PAGE_SIZE, false));
            take(selected, more, DAILY_SIZE, oldKeys);
            popular.addAll(more);
        }
        // Prefer a changed selection, but do not return fewer tracks merely because of Refresh.
        take(selected, personal, DAILY_SIZE, Set.of());
        take(selected, popular, DAILY_SIZE, Set.of());
        take(selected, exploration, DAILY_SIZE, Set.of());
        take(selected, previous.stream().filter(snapshot::allowed).toList(), DAILY_SIZE, Set.of());
        return List.copyOf(selected.values());
    }

    private static void take(Map<String, SearchResult> selected, List<SearchResult> candidates,
                             int target, Set<String> skip) {
        for (SearchResult track : candidates) {
            if (selected.size() >= target) break;
            String key = key(track);
            if (!skip.contains(key)) selected.putIfAbsent(key, track);
        }
    }

    private static List<SearchResult> interleave(List<List<SearchResult>> pools) {
        List<SearchResult> result = new ArrayList<>();
        int longest = pools.stream().mapToInt(List::size).max().orElse(0);
        for (int i = 0; i < longest; i++) {
            for (List<SearchResult> pool : pools) if (i < pool.size()) result.add(pool.get(i));
        }
        return result;
    }

    private static String key(SearchResult track) {
        return track.jamendoId() != null ? "jamendo:" + track.jamendoId() : "local:" + track.songId();
    }

    private static void checkInterrupted() throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }

    private static boolean hasText(String text) { return text != null && !text.isBlank(); }

    private static boolean hasAudio(Song song) {
        if (!hasText(song.getLocalAudioPath())) return hasText(song.getAudioUrl());
        try {
            Path path = Path.of(song.getLocalAudioPath());
            return Files.isRegularFile(path) && Files.isReadable(path);
        } catch (InvalidPathException | SecurityException invalid) { return false; }
    }

    private static final class DailyState {
        final ReentrantLock lock = new ReentrantLock();
        LocalDate day;
        int generation;
        List<SearchResult> tracks = List.of();
    }

    /** Local permissions, history, favorites and taste; remote IDs are never confused with DB IDs. */
    private static final class Snapshot {
        final Map<Long, Song> publicSongs = new HashMap<>();
        final Map<Long, Optional<Song>> knownRemote = new HashMap<>();
        final Set<Long> excluded = new HashSet<>();
        final Map<Long, Integer> artists = new HashMap<>(), genres = new HashMap<>(), moods = new HashMap<>();

        Snapshot(long userId) {
            for (Song song : Factory.INSTANCE.getSongDAO().findAllPublic()) {
                publicSongs.put(song.getId(), song);
                if (song.getJamendoId() != null) knownRemote.put(song.getJamendoId(), Optional.of(song));
            }
            Set<Long> favorites = new HashSet<>(), played = new HashSet<>();
            for (Song favorite : Factory.INSTANCE.getFavoriteSongDAO().findByUserId(userId)) {
                if (favorites.add(favorite.getId())) addTaste(publicSongs.get(favorite.getId()), 2);
            }
            for (PlaybackHistory entry : Factory.INSTANCE.getPlaybackHistoryDAO().findByUserId(userId)) {
                if (played.add(entry.getSongId())) addTaste(publicSongs.get(entry.getSongId()), 1);
            }
            excluded.addAll(favorites);
            excluded.addAll(played);
        }

        void addTaste(Song song, int weight) {
            if (song == null) return;
            artists.merge(song.getArtistId(), weight, Integer::sum);
            if (song.getGenreId() != null) genres.merge(song.getGenreId(), weight, Integer::sum);
            if (song.getMoodId() != null) moods.merge(song.getMoodId(), weight, Integer::sum);
        }

        private List<Long> ranked(Map<Long, Integer> scores) {
            return scores.entrySet().stream().sorted(Map.Entry.<Long, Integer>comparingByValue().reversed()
                    .thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).toList();
        }

        Long topArtist() {
            for (Long id : ranked(artists)) {
                Artist artist = Factory.INSTANCE.getArtistDAO().findById(id);
                if (artist != null && artist.getJamendoId() != null && artist.getJamendoId() > 0) return artist.getJamendoId();
            }
            return null;
        }

        String topTag(boolean genre) {
            for (Long id : ranked(genre ? genres : moods)) {
                String name;
                if (genre) {
                    Genre value = Factory.INSTANCE.getGenreDAO().findById(id);
                    name = value == null ? null : value.getName();
                } else {
                    Mood value = Factory.INSTANCE.getMoodDAO().findById(id);
                    name = value == null ? null : value.getName();
                }
                if (hasText(name)) return MusicTags.queryTag(name);
            }
            return null;
        }

        boolean allowedLocal(Song song) {
            return song != null && song.isPublic() && !excluded.contains(song.getId()) && hasAudio(song);
        }

        boolean allowed(SearchResult track) {
            if (track.songId() != null) return allowedLocal(publicSongs.get(track.songId()));
            if (track.jamendoId() == null || !track.playable()) return false;
            Song saved = known(track.jamendoId());
            return saved == null || (saved.isPublic() && !excluded.contains(saved.getId())
                    && (!hasText(saved.getLocalAudioPath()) || hasAudio(saved)));
        }

        private Song known(long remoteId) {
            return knownRemote.computeIfAbsent(remoteId, id -> Optional.ofNullable(
                    Factory.INSTANCE.getSongDAO().findByJamendoId(id))).orElse(null);
        }

        List<SearchResult> remote(List<JamendoTrack> tracks) throws InterruptedException {
            List<Long> unknown = tracks.stream().map(JamendoTrack::id).filter(id -> id > 0)
                    .filter(id -> !knownRemote.containsKey(id)).distinct().toList();
            if (!unknown.isEmpty()) {
                // Include private records here, but never expose them in the selection.
                for (Song saved : Factory.INSTANCE.getSongDAO().findByJamendoIds(unknown)) {
                    knownRemote.put(saved.getJamendoId(), Optional.of(saved));
                }
                unknown.forEach(id -> knownRemote.putIfAbsent(id, Optional.empty()));
            }
            List<SearchResult> result = new ArrayList<>();
            Set<Long> ids = new HashSet<>();
            for (JamendoTrack track : tracks) {
                checkInterrupted();
                if (track.id() <= 0 || track.artistId() <= 0 || !hasText(track.name()) || !hasText(track.artistName())
                        || !hasText(track.audio()) || (track.albumId() != null &&
                        (track.albumId() <= 0 || !hasText(track.albumName()))) || !ids.add(track.id())) continue;
                SearchResult row = SearchResult.remote(track);
                if (allowed(row)) result.add(row);
            }
            return result;
        }
    }
}
