package sk.upjs.ics.service;

import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Song;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class DiscoverService {
    private final RecommendationService recommendations = Factory.INSTANCE.getRecommendationService();

    public List<Song> getDailySongs(long userId, int limit) {
        return getDailySongs(userId, LocalDate.now(), limit);
    }

    // Explicit date makes the daily selection reproducible in tests.
    public List<Song> getDailySongs(long userId, LocalDate day, int limit) {
        return recommendations.rank(userId, limit, Objects.requireNonNull(day, "day"));
    }
}
