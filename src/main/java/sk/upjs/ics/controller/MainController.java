package sk.upjs.ics.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

public class MainController {

    @FXML
    private Button button;

    @FXML
    void buttonOnAction(ActionEvent event) throws IOException {
        for (int i = 0; i < 100; i++) {
            var loader = new FXMLLoader(getClass().getResource("Secret.fxml"));
            Parent rootPane = loader.load();

            var scene = new Scene(rootPane);
            var stage = new Stage();

            stage.setX(Math.random()*1920);
            stage.setY(Math.random()*1080);
            stage.setTitle("RICKROLL" + " " + Math.random()*1000);
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);

            // otvor okno a cakaj kym ho niekto zavrie
//            stage.showAndWait();
            stage.show();
        }
    }
}