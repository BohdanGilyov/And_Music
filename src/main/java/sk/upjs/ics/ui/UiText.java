package sk.upjs.ics.ui;

import sk.upjs.ics.model.Mood;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/** Texts for dynamically created controls and operation states. */
public final class UiText {
    private UiText() { }
    public static ResourceBundle bundle() {
        return LanguageManager.bundle("sk.upjs.ics.ui_polish");
    }
    public static String text(String key, Object... args) {
        ResourceBundle bundle = bundle();
        String pattern = bundle.getString(key);
        return args.length == 0 ? pattern : new MessageFormat(pattern, bundle.getLocale()).format(args);
    }

    // Display labels only. Database values also serve as Jamendo tags.
    public static String moodName(Mood mood) {
        String name = mood.getName();
        if (name == null) return "";
        String key = "mood." + name.toLowerCase(Locale.ROOT);
        ResourceBundle labels = bundle();
        return labels.containsKey(key) ? labels.getString(key) : name;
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
