package sk.upjs.ics.ui;

import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Label;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** One operation per window. Capture form values before starting the task.
 *  Work runs off the FX thread; handlers run on the FX thread.
 */
public final class UiTask {
    private static final Logger LOG = Logger.getLogger(UiTask.class.getName());
    private boolean running;

    public <T> void run(Node anchor, Label status, Callable<T> work, Consumer<T> success) {
        run(anchor, status, work, success, error -> status.setText(UiText.error(error)));
    }

    public <T> void run(Node anchor, Label status, Callable<T> work, Consumer<T> success,
                        Consumer<Throwable> failure) {
        if (running) return;
        Node root = anchor.getScene() == null ? anchor : anchor.getScene().getRoot();
        while (root.getParent() != null) root = root.getParent();
        Node view = root;
        boolean wasDisabled = view.isDisable();
        running = true;
        view.setDisable(true);
        status.setText(UiText.text("state.loading"));
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return work.call(); }
        };
        task.setOnSucceeded(event -> {
            running = false;
            view.setDisable(wasDisabled);
            if (isOpen(anchor)) success.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            running = false;
            view.setDisable(wasDisabled);
            LOG.log(Level.WARNING, "UI operation failed", task.getException());
            if (isOpen(anchor)) failure.accept(task.getException());
        });
        task.setOnCancelled(event -> {
            running = false;
            view.setDisable(wasDisabled);
            if (isOpen(anchor)) status.setText(UiText.text("state.cancelled"));
        });
        Thread thread = new Thread(task, "music-ui-operation");
        // Let a database transaction or file copy finish if the window closes.
        thread.setDaemon(false);
        thread.start();
    }

    private boolean isOpen(Node anchor) {
        return anchor.getScene() != null && anchor.getScene().getWindow() != null
                && anchor.getScene().getWindow().isShowing();
    }
}
