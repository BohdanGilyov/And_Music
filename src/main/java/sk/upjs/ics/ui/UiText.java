package sk.upjs.ics.ui;

import java.text.MessageFormat;
import java.util.ResourceBundle;

/** Texts for dynamically created controls and operation states. */
public final class UiText {
    private UiText() { }
    public static ResourceBundle bundle() {
        return ResourceBundle.getBundle("sk.upjs.ics.ui_polish", LanguageManager.getLocale());
    }
    public static String text(String key, Object... args) {
        ResourceBundle bundle = bundle();
        String pattern = bundle.getString(key);
        return args.length == 0 ? pattern : new MessageFormat(pattern, bundle.getLocale()).format(args);
    }
    public static String error(Throwable error) {
        String message = error == null ? null : error.getMessage();
        if (error instanceof IllegalArgumentException && message != null) {
            String key = switch (message) {
                case "Invalid artist name." -> "error.artistName";
                case "Invalid song title." -> "error.songTitle";
                case "Playlist name must not be empty." -> "error.playlistName";
                case "Playlist name must be 150 characters or fewer." -> "error.playlistLength";
                case "A musician account is required." -> "error.musician";
                case "Artist is not managed by this user." -> "error.artistAccess";
                case "Album must belong to the same artist." -> "error.albumAccess";
                case "Duration must be positive." -> "song.durationInvalid";
                case "Unknown genre.", "Unknown mood." -> "error.category";
                default -> "error.validation";
            };
            return text(key);
        }
        return text("error.operation");
    }
}
