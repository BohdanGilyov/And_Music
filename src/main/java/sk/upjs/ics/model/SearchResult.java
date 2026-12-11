package sk.upjs.ics.model;

import sk.upjs.ics.api.JamendoTrack;

/** A search row from PostgreSQL or Jamendo. IDs from the two systems are distinct. */
public record SearchResult(Long songId, Long jamendoId, JamendoTrack remoteTrack,
                           String title, String artist, String album,
                           Integer durationSeconds, boolean playable, String coverUrl) {
    public static SearchResult local(Song song, String artist, String album) {
        return local(song, artist, album, null);
    }

    public static SearchResult local(Song song, String artist, String album, String albumCover) {
        return new SearchResult(song.getId(), song.getJamendoId(), null,
                song.getTitle(), artist, album, song.getDurationSeconds(),
                hasText(song.getAudioUrl()) || hasText(song.getLocalAudioPath()),
                hasText(song.getCoverUrl()) ? song.getCoverUrl() : albumCover);
    }

    public static SearchResult remote(JamendoTrack track) {
        return new SearchResult(null, track.id(), track, track.name(),
                track.artistName(), track.albumName(),
                track.duration() > 0 ? track.duration() : null, hasText(track.audio()),
                hasText(track.image()) ? track.image() : track.albumImage());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
