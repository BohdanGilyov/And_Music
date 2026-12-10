package sk.upjs.ics.ui;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.prefs.Preferences;

public final class ThemeManager {
    private static final String STYLE = ThemeManager.class.getResource("/sk/upjs/ics/theme.css").toExternalForm();
    private static final Set<Parent> ROOTS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final BooleanProperty light = new SimpleBooleanProperty(loadLight());

    private ThemeManager() { }

    public static Scene createScene(Parent root) {
        apply(root);
        return new Scene(root);
    }

    public static void apply(Parent root) {
        if (!root.getStylesheets().contains(STYLE)) root.getStylesheets().add(STYLE);
        if (!root.getStyleClass().contains("music-theme")) root.getStyleClass().add("music-theme");
        ROOTS.add(root);
        update(root);
    }

    public static void toggle() {
        light.set(!light.get());
        for (Parent root : ROOTS) update(root);
        try {
            Preferences.userNodeForPackage(ThemeManager.class).putBoolean("light", light.get());
        } catch (SecurityException | IllegalStateException ignored) {
            // Theme switching remains available if the OS denies saving preferences.
        }
    }

    public static void bindToggle(Button button) {
        button.textProperty().bind(light.map(value -> LanguageManager.text(
                value ? "theme.dark" : "theme.light")));
    }

    private static void update(Parent root) {
        root.getStyleClass().remove("light-theme");
        if (light.get()) root.getStyleClass().add("light-theme");
    }

    private static boolean loadLight() {
        try {
            return Preferences.userNodeForPackage(ThemeManager.class).getBoolean("light", false);
        } catch (SecurityException | IllegalStateException ignored) {
            return false;
        }
    }
}
