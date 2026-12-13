package sk.upjs.ics.service;

import sk.upjs.ics.DAO.JamendoDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.api.MusicTags;
import sk.upjs.ics.model.Genre;
import sk.upjs.ics.model.PlaybackHistory;
import sk.upjs.ics.model.SearchResult;
import sk.upjs.ics.model.Song;

import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Supplier;

public class DiscoverService {
    private static final int PAGE_SIZE = 100;
    private final Supplier<JamendoDAO> jamendo;

    // Home and Discover share one shuffled page for the current account.
    private long cachedUser;
    private LocalDate cachedDay;
    private String cachedTag;
    private int nextOffset;
    private List<JamendoTrack> page = List.of();

    public DiscoverService() { this(Factory.INSTANCE::getJamendoDAO); }

    DiscoverService(Supplier<JamendoDAO> jamendo) { this.jamendo = jamendo; }

    public record Selection(List<SearchResult> tracks, boolean offline) { }

    public Selection getDailySelection(long userId, int limit, boolean refresh) {
        return getDailySelection(userId, LocalDate.now(), limit, refresh);
    }

    Selection getDailySelection(long userId, LocalDate day, int limit, boolean refresh) {
        if (limit < 1 || limit > 20) throw new IllegalArgumentException("Limit must be between 1 and 20.");
        List<Song> favorites = Factory.INSTANCE.getFavoriteSongService().getFavorites(userId);
        String tag = favoriteTag(favorites);
        Set<Long> excluded = new HashSet<>();
        for (Song song : favorites) excluded.add(song.getId());
        for (PlaybackHistory play : Factory.INSTANCE.getPlaybackHistoryDAO().findByUserId(userId)) {
            excluded.add(play.getSongId());
        }

        boolean samePage = userId == cachedUser && day.equals(cachedDay) && Objects.equals(tag, cachedTag);
        if (!samePage || refresh) {
            int offset = samePage ? nextOffset : 0;
            try {
                List<JamendoTrack> tracks = jamendo.get().discover(tag, offset, PAGE_SIZE);
                // Keep the last useful page if Refresh reaches the end of the catalog.
                if (offset == 0 || !tracks.isEmpty()) page = new ArrayList<>(tracks);
                nextOffset = tracks.size() < PAGE_SIZE ? 0 : offset + PAGE_SIZE;
                if (samePage) Collections.shuffle(page);
                else Collections.shuffle(page, new Random(userId + day.toEpochDay()));
                cachedUser = userId;
                cachedDay = day;
                cachedTag = tag;
            } catch (IOException | IllegalStateException unavailable) {
                cachedDay = null; // Retry on the next visit.
                return new Selection(localTracks(excluded, userId, day, limit), true);
            }
        }
        // Recheck the page even on a cache hit. The user may have played or liked a track.
        return new Selection(unheardTracks(excluded, limit), false);
    }

    private String favoriteTag(List<Song> favorites) {
        Map<Long, Integer> counts = new HashMap<>();
        for (Song song : favorites) {
            Long genre = song.getGenreId();
            if (song.isPublic() && genre != null) {
                counts.put(genre, counts.getOrDefault(genre, 0) + 1);
            }
        }
        // Favorites arrive newest first. Keep the first genre in a tie.
        Long best = null;
        int most = 0;
        for (Song song : favorites) {
            int count = counts.getOrDefault(song.getGenreId(), 0);
            if (song.isPublic() && count > most) {
                best = song.getGenreId();
                most = count;
            }
        }
        if (best == null) return null; // Jamendo returns popular songs without a tag.
        Genre genre = Factory.INSTANCE.getGenreDAO().findById(best);
        return genre == null ? null : MusicTags.queryTag(genre.getName());
    }

    private List<SearchResult> unheardTracks(Set<Long> excluded, int limit) {
        // History uses database IDs. Resolve the page's Jamendo IDs in one query.
        List<Long> ids = page.stream().map(JamendoTrack::id).toList();
        Set<Long> skip = new HashSet<>();
        for (Song saved : Factory.INSTANCE.getSongDAO().findByJamendoIds(ids)) {
            if (!saved.isPublic() || excluded.contains(saved.getId())
                    || (hasText(saved.getLocalAudioPath()) && !PlaybackService.hasAudio(saved))) {
                skip.add(saved.getJamendoId());
            }
        }

        List<SearchResult> result = new ArrayList<>();
        for (JamendoTrack track : page) {
            if (track.id() <= 0 || track.artistId() <= 0 || !hasText(track.audio())
                    || !hasText(track.name()) || !hasText(track.artistName())) continue;
            if (track.albumId() != null && (track.albumId() <= 0 || !hasText(track.albumName()))) continue;
            if (cachedTag != null && !track.genres().isEmpty()
                    && track.genres().stream().map(MusicTags::queryTag).noneMatch(cachedTag::equals)) continue;
            if (!skip.add(track.id())) continue;
            result.add(SearchResult.remote(track));
            if (result.size() == limit) break;
        }
        return result;
    }

    private List<SearchResult> localTracks(Set<Long> excluded, long userId, LocalDate day, int limit) {
        List<Song> local = new ArrayList<>();
        for (Song song : Factory.INSTANCE.getSongDAO().findAllPublic()) {
            if (!excluded.contains(song.getId()) && hasText(song.getLocalAudioPath())
                    && PlaybackService.hasAudio(song)) local.add(song);
        }
        Collections.shuffle(local, new Random(userId + day.toEpochDay()));
        return Factory.INSTANCE.getSearchService().describeAll(local.subList(0, Math.min(limit, local.size())));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
