package sk.upjs.ics.service;

import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Song;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RecommendationService {
    public List<Song> getRecommendations(long userId, int limit) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("Limit must be between 1 and 100.");
        }

        Set<Long> favoriteIds = new HashSet<>();
        Set<Long> genres = new HashSet<>();
        for (Song song : Factory.INSTANCE.getFavoriteSongService().getFavorites(userId)) {
            favoriteIds.add(song.getId());
            if (song.isPublic() && song.getGenreId() != null) {
                genres.add(song.getGenreId());
            }
        }

        List<Song> candidates = new ArrayList<>();
        for (Song song : Factory.INSTANCE.getSongDAO().findAllPublic()) {
            if (favoriteIds.contains(song.getId())) continue;
            if (!genres.isEmpty() && !genres.contains(song.getGenreId())) continue;
            if (PlaybackService.hasAudio(song)) candidates.add(song);
        }

        Collections.shuffle(candidates);
        return candidates.subList(0, Math.min(limit, candidates.size()));
    }
}
