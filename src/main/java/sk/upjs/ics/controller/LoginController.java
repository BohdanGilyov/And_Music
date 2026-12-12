package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;
import sk.upjs.ics.ui.WindowFrame;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;
import sk.upjs.ics.ui.LanguageManager;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoginController {
    private static final Logger LOG = Logger.getLogger(LoginController.class.getName());

    @FXML
    private Button themeButton;

    @FXML
    private ComboBox<String> languageBox;

    @FXML
    private void initialize() {
        ThemeManager.bindToggle(themeButton);
        languageBox.getItems().setAll(
                LanguageManager.text("language.english"),
                LanguageManager.text("language.slovak"),
                LanguageManager.text("language.ukrainian"));
        languageBox.setValue(languageForCurrentLocale());
    }

    @FXML
    private void handleLanguageChanged() {
        int selected = languageBox.getSelectionModel().getSelectedIndex();
        if (selected < 0) {
            return;
        }
        String languageCode = switch (selected) {
            case 0 -> "en";
            case 1 -> "sk";
            case 2 -> "uk";
            default -> throw new IllegalStateException("Unexpected language selection.");
        };
        if (languageCode.equals(LanguageManager.getLanguageCode())) {
            return;
        }

        String username = usernameField.getText();
        String password = passwordField.getText();
        try {
            LanguageManager.setLanguage(languageCode);
        } catch (IllegalStateException e) {
            errorLabel.setText(LanguageManager.text("language.saveFailed"));
            languageBox.setValue(languageForCurrentLocale());
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Login.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent loginView = loader.load();
            LoginController controller = loader.getController();
            controller.usernameField.setText(username);
            controller.passwordField.setText(password);
            Stage stage = (Stage) usernameField.getScene().getWindow();
            WindowFrame.replaceScene(stage, loginView, LanguageManager.text("app.login.title"));
        } catch (IOException e) {
            throw new IllegalStateException("Could not reload the login screen.", e);
        }
    }

    private String languageForCurrentLocale() {
        return switch (LanguageManager.getLanguageCode()) {
            case "sk" -> LanguageManager.text("language.slovak");
            case "uk" -> LanguageManager.text("language.ukrainian");
            default -> LanguageManager.text("language.english");
        };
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
            errorLabel.setText(LanguageManager.text("login.error.required"));
            return;
        }

        try {
            User user = Factory.INSTANCE.getRegisterService().authenticate(usernameOrEmail, password);
            openMain(user);
        } catch (RuntimeException error) {
            LOG.log(Level.WARNING, "Could not authenticate: " + error.getClass().getSimpleName());
            errorLabel.setText(LanguageManager.text("database.unavailable"));
        }
    }

    private void openMain(User user) {
        try {
            if (user == null) {
                errorLabel.setText(LanguageManager.text("login.error.invalid"));
                return;
            }

            FXMLLoader mainLoader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/Main.fxml"));
            mainLoader.setResources(LanguageManager.getBundle());
            Parent mainView = mainLoader.load();
            MainController mainController = mainLoader.getController();
            mainController.setUser(user);

            Stage stage = (Stage) usernameField.getScene().getWindow();
            WindowFrame.replaceScene(stage, mainView, "&Music");
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.SEVERE, "Could not open Main.fxml", e);
            errorLabel.setText(LanguageManager.text("login.error.openMain"));
        }
    }

    @FXML
    public void handleRegister(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/sk/upjs/ics/Register.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent registrationView = loader.load();

            Stage registrationStage = new Stage(WindowFrame.stageStyle());
            registrationStage.setTitle(LanguageManager.text("app.register.title"));
            registrationStage.initOwner(usernameField.getScene().getWindow());
            registrationStage.initModality(Modality.WINDOW_MODAL);
            registrationStage.setResizable(WindowFrame.usesNativeFrames());
            registrationStage.setScene(WindowFrame.formScene(registrationStage, registrationView));
            registrationStage.show();
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Could not open Register.fxml", e);
            errorLabel.setText(LanguageManager.text("login.error.openRegister"));
        }
    }
}
