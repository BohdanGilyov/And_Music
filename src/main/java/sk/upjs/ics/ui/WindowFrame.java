package sk.upjs.ics.ui;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/** Application-owned controls for undecorated stages, shared by every scene. */
public final class WindowFrame {
    private WindowFrame() {}

    public static Scene scene(Stage stage, Parent content) {
        Button minimize = button("−", "window.minimize", () -> stage.setIconified(true));
        Button maximize = button("□", "window.maximize", () -> stage.setMaximized(!stage.isMaximized()));
        maximize.visibleProperty().bind(stage.resizableProperty());
        maximize.managedProperty().bind(maximize.visibleProperty());
        Button close = button("×", "account.close", stage::close);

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

    private static Button button(String symbol, String key, Runnable action) {
        Button button = new Button(symbol);
        String label = LanguageManager.text(key);
        button.setAccessibleText(label);
        button.setTooltip(new Tooltip(label));
        button.setOnAction(e -> action.run());
        return button;
    }

    public static void style(Dialog<?> dialog) {
        dialog.initStyle(StageStyle.UNDECORATED);
        ThemeManager.apply(dialog.getDialogPane());
    }
}
