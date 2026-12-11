package sk.upjs.ics.ui;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

public final class LanguageManager {
    private static final String BUNDLE_NAME = "sk.upjs.ics.messages";
    private static Locale locale = loadLocale();

    private LanguageManager() { }

    public static Locale getLocale() {
        return locale;
    }

    public static ResourceBundle getBundle() {
        return bundle(BUNDLE_NAME);
    }

    public static ResourceBundle bundle(String baseName) {
        return ResourceBundle.getBundle(baseName, locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }

    public static String text(String key, Object... arguments) {
        String pattern = getBundle().getString(key);
        return arguments.length == 0
                ? pattern
                : new MessageFormat(pattern, locale).format(arguments);
    }

    public static void setLanguage(String languageCode) {
        Locale next = switch (languageCode) {
            case "sk" -> Locale.forLanguageTag("sk");
            case "uk" -> Locale.forLanguageTag("uk");
            case "en" -> Locale.ENGLISH;
            default -> throw new IllegalArgumentException("Unsupported language: " + languageCode);
        };
        try {
            Preferences.userNodeForPackage(LanguageManager.class)
                    .put("language", next.getLanguage());
        } catch (SecurityException | IllegalStateException e) {
            throw new IllegalStateException("Could not save the selected language.", e);
        }
        locale = next;
    }

    public static String getLanguageCode() {
        return locale.getLanguage();
    }

    public static void localizeAlertButtons(Alert alert) {
        List<ButtonType> localized = new ArrayList<>();
        for (ButtonType button : alert.getButtonTypes()) {
            ButtonBar.ButtonData data = button.getButtonData();
            if (data == ButtonBar.ButtonData.OK_DONE) {
                localized.add(new ButtonType(text("common.ok"), data));
            } else if (data == ButtonBar.ButtonData.CANCEL_CLOSE) {
                localized.add(new ButtonType(text("common.cancel"), data));
            } else {
                localized.add(button);
            }
        }
        alert.getButtonTypes().setAll(localized);
    }

    private static Locale loadLocale() {
        String system = Locale.getDefault().getLanguage();
        String fallback = switch (system) { case "sk", "uk" -> system; default -> "en"; };
        String language;
        try {
            language = Preferences.userNodeForPackage(LanguageManager.class)
                    .get("language", fallback);
        } catch (SecurityException | IllegalStateException e) {
            language = fallback;
        }
        return switch (language) {
            case "sk" -> Locale.forLanguageTag("sk");
            case "uk" -> Locale.forLanguageTag("uk");
            default -> Locale.ENGLISH;
        };
    }
}