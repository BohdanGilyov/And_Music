package sk.upjs.ics.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/** Small, theme-aware vector icons; independent of installed fonts. */
public final class Icons {
    private Icons() {}

    public enum Symbol {
        PREVIOUS("M19 5 L8 12 L19 19 Z M5 5 V19", false),
        NEXT("M5 5 L16 12 L5 19 Z M19 5 V19", false),
        PLAY("M7 4 L20 12 L7 20 Z", true),
        PAUSE("M6 4 H10 V20 H6 Z M14 4 H18 V20 H14 Z", true),
        STOP("M5 5 H19 V19 H5 Z", true),
        REPEAT("M3 10 V8 A3 3 0 0 1 6 5 H20 M17 2 L20 5 L17 8 M21 14 V16 A3 3 0 0 1 18 19 H4 M7 16 L4 19 L7 22", false),
        REPEAT_ONE("M3 10 V8 A3 3 0 0 1 6 5 H20 M17 2 L20 5 L17 8 M21 14 V16 A3 3 0 0 1 18 19 H4 M7 16 L4 19 L7 22 M10 10 L12 8.5 V15", false),
        SHUFFLE("M3 6 H6 C11 6 13 18 18 18 H21 M18 15 L21 18 L18 21 M3 18 H6 C11 18 13 6 18 6 H21 M18 3 L21 6 L18 9", false),
        QUEUE("M4 5 H20 M4 10 H20 M4 15 H12 M4 20 H12 M16 14 L21 17 L16 20 Z", false),
        MUSIC("M9 18 V5 L20 3 V15 M9 8 L20 6 M9 18 A3 2 0 1 1 3 18 A3 2 0 1 1 9 18 M20 15 A3 2 0 1 1 14 15 A3 2 0 1 1 20 15", false),
        HEART("M12 20.5 L4 12.5 C-1 7 6 1 12 7 C18 1 25 7 20 12.5 Z", false),
        HEART_FILLED("M12 20.5 L4 12.5 C-1 7 6 1 12 7 C18 1 25 7 20 12.5 Z", true),
        ADD("M12 4 V20 M4 12 H20", false),
        CLOSE("M6 6 L18 18 M18 6 L6 18", false),
        MINIMIZE("M6 12 H18", false),
        MAXIMIZE("M6 6 H18 V18 H6 Z", false);

        private final String path;
        private final boolean filled;
        Symbol(String path, boolean filled) { this.path = path; this.filled = filled; }
    }

    public static Node create(Symbol symbol) {
        SVGPath path = new SVGPath();
        path.setContent(symbol.path);
        path.getStyleClass().add(symbol.filled ? "vector-icon-fill" : "vector-icon-stroke");
        if (symbol == Symbol.HEART_FILLED) path.getStyleClass().add("vector-icon-favorite");
        Rectangle bounds = new Rectangle(24, 24, Color.TRANSPARENT);
        Group icon = new Group(bounds, path);
        icon.setMouseTransparent(true);
        return icon;
    }

    public static void set(Button button, Symbol symbol) {
        if (button.getProperties().get(Symbol.class) == symbol) return;
        button.getProperties().put(Symbol.class, symbol);
        button.setText(null);
        button.setGraphic(create(symbol));
    }

    public static void describe(Button button, String description) {
        if (description.equals(button.getAccessibleText())) return;
        button.setAccessibleText(description);
        button.setTooltip(new Tooltip(description));
    }
}
