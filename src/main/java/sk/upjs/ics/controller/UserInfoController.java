package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import sk.upjs.ics.model.User;
import sk.upjs.ics.ui.LanguageManager;

import java.io.IOException;
import java.util.Objects;
import java.util.Locale;

public class UserInfoController {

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
    private Label usernameLabel;

    @FXML
    private Label emailLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Label createdAtLabel;

    private User user;

    public void setUser(User user) {
        this.user = Objects.requireNonNull(user, "user");
        usernameLabel.setText(displayValue(user.getUsername()));
        emailLabel.setText(displayValue(user.getEmail()));
        roleLabel.setText(user.getRole() == null
                ? LanguageManager.text("role.unknown")
                : LanguageManager.text("role."
                + user.getRole().name().toLowerCase(Locale.ROOT)));
        statusLabel.setText(LanguageManager.text(
                user.isActive() ? "account.active" : "account.inactive"));
        createdAtLabel.setText(user.getCreatedAt() == null
                ? LanguageManager.text("account.notAvailable")
                : user.getCreatedAt().toLocalDate().toString());
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/sk/upjs/ics/Login.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent loginView = loader.load();
            Stage infoStage = (Stage) usernameLabel.getScene().getWindow();
            Stage mainStage = (Stage) infoStage.getOwner();
            mainStage.setScene(ThemeManager.createScene(loginView));
            mainStage.setTitle(LanguageManager.text("app.login.title"));
            infoStage.close();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            ThemeManager.apply(alert.getDialogPane());
            LanguageManager.localizeAlertButtons(alert);
            alert.initOwner(usernameLabel.getScene().getWindow());
            alert.setTitle(LanguageManager.text("account.logoutFailed"));
            alert.setHeaderText(LanguageManager.text("account.openLoginFailed"));
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) usernameLabel.getScene().getWindow();
        stage.close();
    }

    private String displayValue(String value) {
        return value == null || value.isBlank()
                ? LanguageManager.text("account.notProvided") : value;
    }
}
