package sk.upjs.ics.api;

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
        String shareUrl
) {
}