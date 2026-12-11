package sk.upjs.ics.ui;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Modality;

/** Shared window creation. Linux/WSLg uses native window manager controls. */
public final class WindowFrame {
    private WindowFrame() {}

    public static boolean usesNativeFrames() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("linux");
    }

    public static StageStyle stageStyle() {
        return usesNativeFrames() ? StageStyle.DECORATED : StageStyle.UNDECORATED;
    }

    public static Scene formScene(Stage stage, Parent content) {
        if (!usesNativeFrames()) return scene(stage, content);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefViewportWidth(content.prefWidth(-1));
        scroll.setPrefViewportHeight(content.prefHeight(-1));
        return scene(stage, scroll);
    }

    /** Change screens without inheriting the old scene's incompatible dimensions. */
    public static void replaceScene(Stage stage, Parent content, String title) {
        replaceScene(stage, scene(stage, content), title);
    }

    /** Also accepts an already prepared scene (used by language reload). */
    public static void replaceScene(Stage stage, Scene nextScene, String title) {
        boolean wasMaximized = stage.isMaximized();
        boolean wasFullScreen = stage.isFullScreen();
        double oldX = stage.getX();
        double oldY = stage.getY();
        double oldWidth = stage.getWidth();
        double oldHeight = stage.getHeight();
        Scene oldScene = stage.getScene();
        // Undecorated stages have no native frame; decorated stages may have insets.
        double frameWidth = 0;
        double frameHeight = 0;
        if (stage.getStyle() == StageStyle.DECORATED && oldScene != null
                && Double.isFinite(oldWidth) && Double.isFinite(oldHeight)) {
            frameWidth = Math.max(0, oldWidth - oldScene.getWidth());
            frameHeight = Math.max(0, oldHeight - oldScene.getHeight());
        }

        // Reset window state before changing the scene. The old login window can
        // be considerably smaller than the minimum size of the main BorderPane.
        if (wasFullScreen) stage.setFullScreen(false);
        if (wasMaximized) stage.setMaximized(false);
        stage.setMinWidth(0);
        stage.setMinHeight(0);
        stage.setScene(nextScene);
        stage.setTitle(title);

        Parent root = nextScene.getRoot();
        root.applyCss();
        double minWidth = Math.ceil(root.minWidth(-1) + frameWidth);
        double minHeight = Math.ceil(root.minHeight(-1) + frameHeight);
        stage.setMinWidth(minWidth);
        stage.setMinHeight(minHeight);

        boolean keepBounds = !wasMaximized && !wasFullScreen
                && Double.isFinite(oldWidth) && Double.isFinite(oldHeight)
                && oldWidth >= minWidth && oldHeight >= minHeight;
        if (keepBounds) {
            stage.setWidth(oldWidth);
            stage.setHeight(oldHeight);
            if (Double.isFinite(oldX)) stage.setX(oldX);
            if (Double.isFinite(oldY)) stage.setY(oldY);
        } else {
            stage.sizeToScene();
            // Explicit dimensions also cover a deferred native sizeToScene request.
            stage.setWidth(Math.max(minWidth, Math.ceil(root.prefWidth(-1) + frameWidth)));
            stage.setHeight(Math.max(minHeight, Math.ceil(root.prefHeight(-1) + frameHeight)));
            stage.centerOnScreen();
        }

        // Restore maximization after the scene has been attached, not during
        // replacement. Ignore a stale callback if another screen was opened.
        Platform.runLater(() -> {
            if (!stage.isShowing() || stage.getScene() != nextScene) return;
            root.applyCss();
            root.layout();
            if (wasMaximized) stage.setMaximized(true);
            if (wasFullScreen) stage.setFullScreen(true);
        });
    }

    public static Scene scene(Stage stage, Parent content) {
        if (stage.getStyle() == StageStyle.DECORATED) return ThemeManager.createScene(content);
        Button minimize = button(Icons.Symbol.MINIMIZE, "window.minimize", () -> stage.setIconified(true));
        minimize.setVisible(stage.getModality() == Modality.NONE);
        minimize.managedProperty().bind(minimize.visibleProperty());
        Button maximize = button(Icons.Symbol.MAXIMIZE, "window.maximize", () -> stage.setMaximized(!stage.isMaximized()));
        maximize.visibleProperty().bind(stage.resizableProperty());
        maximize.managedProperty().bind(maximize.visibleProperty());
        Button close = button(Icons.Symbol.CLOSE, "account.close", stage::close);

        Region drag = new Region();
        HBox.setHgrow(drag, Priority.ALWAYS);
        double[] offset = new double[2];
        drag.setOnMousePressed(e -> {
            offset[0] = e.getScreenX() - stage.getX();
            offset[1] = e.getScreenY() - stage.getY();
        });
        drag.setOnMouseDragged(e -> {
            if (e.isPrimaryButtonDown() && !stage.isMaximized()) {
                stage.setX(e.getScreenX() - offset[0]);
                stage.setY(e.getScreenY() - offset[1]);
            }
        });
        drag.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && stage.isResizable())
                stage.setMaximized(!stage.isMaximized());
        });

        HBox bar = new HBox(drag, minimize, maximize, close);
        bar.getStyleClass().add("window-bar");
        BorderPane frame = new BorderPane(content);
        frame.setTop(bar);
        Region grip = new Region();
        grip.setMaxSize(14, 14);
        grip.setPrefSize(14, 14);
        grip.setCursor(Cursor.SE_RESIZE);
        grip.visibleProperty().bind(stage.resizableProperty().and(stage.maximizedProperty().not()));
        StackPane.setAlignment(grip, Pos.BOTTOM_RIGHT);
        double[] edge = new double[2];
        grip.setOnMousePressed(e -> {
            edge[0] = stage.getWidth() - e.getScreenX();
            edge[1] = stage.getHeight() - e.getScreenY();
        });
        grip.setOnMouseDragged(e -> {
            stage.setWidth(Math.max(frame.minWidth(-1), e.getScreenX() + edge[0]));
            stage.setHeight(Math.max(frame.minHeight(-1), e.getScreenY() + edge[1]));
        });
        return ThemeManager.createScene(new StackPane(frame, grip));
    }

    private static Button button(Icons.Symbol symbol, String key, Runnable action) {
        Button button = new Button();
        Icons.set(button, symbol);
        Icons.describe(button, LanguageManager.text(key));
        button.setOnAction(e -> action.run());
        return button;
    }

    public static void style(Dialog<?> dialog) {
        // Native decorations provide a close button and window-manager sizing.
        // Use the owning window's modality, not application-wide modality.
        dialog.initStyle(StageStyle.DECORATED);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setResizable(true);
        ThemeManager.apply(dialog.getDialogPane());
    }
}
