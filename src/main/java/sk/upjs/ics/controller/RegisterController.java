package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

public class RegisterController {

    @FXML
    private TextField usernameField;

    @FXML
    private TextField emailField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label messageLabel;

    @FXML
    private void handleCreateAccount() {
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirmation = confirmPasswordField.getText();

        messageLabel.setStyle("-fx-text-fill: -music-danger; -fx-font-size: 12px;");
        messageLabel.setText("");

        if (username.isBlank() || email.isBlank()
                || password.isBlank() || confirmation.isBlank()) {
            messageLabel.setText("Fill in all fields.");
            return;
        }

        if (!password.equals(confirmation)) {
            messageLabel.setText("Passwords do not match.");
            return;
        }

        try {
            User registeredUser = Factory.INSTANCE.getRegisterService()
                    .register(username, email, password);
            if (registeredUser == null) {
                messageLabel.setText("Account could not be created.");
                return;
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            ThemeManager.apply(alert.getDialogPane());
            alert.initOwner(usernameField.getScene().getWindow());
            alert.setTitle("Registration complete");
            alert.setHeaderText(null);
            alert.setContentText("Your account has been created. You can now log in.");
            alert.showAndWait();
            closeWindow();
        } catch (IllegalArgumentException e) {
            messageLabel.setText(e.getMessage());
        } catch (UnsupportedOperationException e) {
            messageLabel.setText("Registration storage is not implemented yet.");
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.close();
    }
}
