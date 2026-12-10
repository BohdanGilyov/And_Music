package sk.upjs.ics;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import sk.upjs.ics.ui.ThemeManager;
import sk.upjs.ics.ui.LanguageManager;
import javafx.stage.Stage;

public class MusicApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        var loader = new FXMLLoader(getClass().getResource("ArtistManagement.fxml"));
        loader.setResources(LanguageManager.getBundle());
        Parent rootPane = loader.load();
        var scene = ThemeManager.createScene(rootPane);
        stage.setTitle(LanguageManager.text("app.login.title"));
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

}