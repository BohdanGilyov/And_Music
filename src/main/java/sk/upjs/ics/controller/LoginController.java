package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

import java.io.IOException;

public class LoginController {

    @FXML
    private Button themeButton;

    @FXML
    private void initialize() {
        ThemeManager.bindToggle(themeButton);
    }

    @FXML
    private void handleToggleTheme() {
        ThemeManager.toggle();
    }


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
            User user = Factory.INSTANCE.getRegisterService().authenticate(usernameOrEmail, password);
            if (user == null) {
                errorLabel.setText("Invalid username/email or password.");
                return;
            }

            FXMLLoader mainLoader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Main.fxml"));
            Parent mainView = mainLoader.load();
            MainController mainController = mainLoader.getController();
            mainController.setUser(user);

            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setScene(ThemeManager.createScene(mainView));
            stage.setTitle("&Music");
        } catch (UnsupportedOperationException e) {
            errorLabel.setText("Login is not available yet.");
        } catch (IOException e) {
            errorLabel.setText("Could not open the main screen.");
        }
    }

    @FXML
    public void handleRegister(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/sk/upjs/ics/Register.fxml"));
            Parent registrationView = loader.load();

            Stage registrationStage = new Stage();
            registrationStage.setTitle("Create account - &Music");
            registrationStage.setScene(ThemeManager.createScene(registrationView));
            registrationStage.initOwner(usernameField.getScene().getWindow());
            registrationStage.initModality(Modality.WINDOW_MODAL);
            registrationStage.setResizable(false);
            registrationStage.show();
        } catch (IOException e) {
            errorLabel.setText("Could not open the registration window.");
        }
    }
}
