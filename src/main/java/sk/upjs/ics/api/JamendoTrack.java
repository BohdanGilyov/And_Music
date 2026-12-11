package sk.upjs.ics.api;

import java.util.List;

public record JamendoTrack(
        long id,
        String name,
        int duration,

        long artistId,
        String artistName,

        Long albumId,
        String albumName,

        String image,
        String albumImage,
        String audio,
        String licenseUrl,
        String shareUrl,
        List<String> genres,
        List<String> moodTags
) {
    public JamendoTrack {
        genres = genres == null ? List.of() : List.copyOf(genres);
        moodTags = moodTags == null ? List.of() : List.copyOf(moodTags);
    }

    // Preserve all existing callers, fixtures and tests without musicinfo metadata.
    public JamendoTrack(long id, String name, int duration, long artistId, String artistName,
                        Long albumId, String albumName, String image, String albumImage,
                        String audio, String licenseUrl, String shareUrl) {
        this(id, name, duration, artistId, artistName, albumId, albumName, image, albumImage,
                audio, licenseUrl, shareUrl, List.of(), List.of());
    }
}
