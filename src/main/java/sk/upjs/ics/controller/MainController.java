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
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Secret.fxml"));
        Parent rootPane = loader.load();
        Stage stage = new Stage();
        stage.setTitle("RICKROLL");
        stage.setScene(new Scene(rootPane));
        stage.initOwner(button.getScene().getWindow());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.show();
    }

}