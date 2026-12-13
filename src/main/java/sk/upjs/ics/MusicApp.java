package sk.upjs.ics;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import sk.upjs.ics.ui.WindowFrame;
import sk.upjs.ics.ui.LanguageManager;
import javafx.stage.Stage;

public class MusicApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        var loader = new FXMLLoader(getClass().getResource("Login.fxml"));
        loader.setResources(LanguageManager.getBundle());
        Parent rootPane = loader.load();
        stage.initStyle(WindowFrame.stageStyle());
        var scene = WindowFrame.scene(stage, rootPane);
        stage.setTitle(LanguageManager.text("app.login.title"));
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        DatabaseConnection.close();
    }

    public static void main(String[] args) {
        launch(args);
    }

}
