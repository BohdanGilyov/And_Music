package sk.upjs.ics.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.AuthService;

import java.io.IOException;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    @FXML
    public void handleLogin(ActionEvent event) {
        String usernameOrEmail = usernameField.getText().trim();
        String password = passwordField.getText();

        errorLabel.setText("");
        if (usernameOrEmail.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Enter your username/email and password.");
            return;
        }

        try {
            User user = new AuthService().authenticate(usernameOrEmail, password);
            if (user == null) {
                errorLabel.setText("Invalid username/email or password.");
                return;
            }

            Parent mainView = FXMLLoader.load(getClass().getResource("/sk/upjs/ics/Main.fxml"));
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setScene(new Scene(mainView));
            stage.setTitle("&Music");
        } catch (UnsupportedOperationException e) {
            errorLabel.setText("Login is not available yet.");
        } catch (IOException e) {
            errorLabel.setText("Could not open the main screen.");
        }
    }

    @FXML
    public void handleRegister(ActionEvent event) {
        errorLabel.setText("Registration is not available yet.");
    }
}
