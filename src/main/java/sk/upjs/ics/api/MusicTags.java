package sk.upjs.ics.api;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Maps Jamendo tags to the existing single genre/mood columns without inventing metadata. */
public final class MusicTags {
    private MusicTags() { }

    public static String normalize(String value) {
        String tag = value.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_-]+", "");
        return switch (tag) {
            case "r&b", "rhythmandblues" -> "rnb";
            case "romance", "romantic" -> "romantic";
            case "relax", "relaxation", "relaxed" -> "relaxed";
            default -> tag;
        };
    }

    public static String queryTag(String value) {
        return switch (normalize(value)) {
            case "romantic" -> "romance";
            case "relaxed" -> "relaxation";
            default -> normalize(value);
        };
    }

    public static Long firstKnown(List<String> tags, Map<String, Long> normalizedCatalog) {
        for (String tag : tags) {
            Long id = normalizedCatalog.get(normalize(tag));
            if (id != null) return id;
        }
        return null;
    }
}
