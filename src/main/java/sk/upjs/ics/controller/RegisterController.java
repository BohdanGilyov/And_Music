package sk.upjs.ics.controller;

import sk.upjs.ics.ui.WindowFrame;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.RegisterService;
import sk.upjs.ics.ui.LanguageManager;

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
    private void initialize() {
        usernameField.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> {
            String name = change.getControlNewText();
            if (name.codePointCount(0, name.length()) <= RegisterService.MAX_USERNAME_LENGTH) {
                messageLabel.setText("");
                return change;
            }
            messageLabel.setText(LanguageManager.text("register.validation.usernameLong"));
            return null;
        }));
    }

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
            messageLabel.setText(LanguageManager.text("register.error.required"));
            return;
        }

        if (!password.equals(confirmation)) {
            messageLabel.setText(LanguageManager.text("register.error.passwordMismatch"));
            return;
        }

        User registeredUser;
        try {
            registeredUser = Factory.INSTANCE.getRegisterService().register(username, email, password);
        } catch (IllegalArgumentException error) {
            messageLabel.setText(localizeRegistrationError(error.getMessage()));
            return;
        } catch (RuntimeException error) {
            messageLabel.setText(LanguageManager.text("database.unavailable"));
            return;
        }
        showRegistered(registeredUser);
    }

    private void showRegistered(User registeredUser) {
        if (registeredUser == null) {
            messageLabel.setText(LanguageManager.text("register.error.failed"));
            return;
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        WindowFrame.style(alert);
        LanguageManager.localizeAlertButtons(alert);
        alert.initOwner(usernameField.getScene().getWindow());
        alert.setTitle(LanguageManager.text("register.success.title"));
        alert.setHeaderText(null);
        alert.setContentText(LanguageManager.text("register.success.message"));
        alert.showAndWait();
        closeWindow();
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.close();
    }

    private String localizeRegistrationError(String message) {
        String key = switch (message == null ? "" : message) {
            case "Username must not be empty." -> "register.validation.usernameRequired";
            case "Username is too long." -> "register.validation.usernameLong";
            case "Invalid email address." -> "register.validation.emailInvalid";
            case "Email must not be empty." -> "register.validation.emailRequired";
            case "Password must not be empty." -> "register.validation.passwordRequired";
            case "Password must contain at least 8 characters."
                    -> "register.validation.passwordShort";
            case "Username is already taken." -> "register.validation.usernameTaken";
            case "Email is already registered." -> "register.validation.emailTaken";
            default -> null;
        };
        return key == null
                ? (message == null ? LanguageManager.text("register.error.failed") : message)
                : LanguageManager.text(key);
    }
}
