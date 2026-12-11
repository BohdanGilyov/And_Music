package sk.upjs.ics.ui;

public final class MusicUpdateText {
    private MusicUpdateText() { }
    public static String text(String key) {
        return LanguageManager.bundle("sk.upjs.ics.music_update").getString(key);
    }
}
