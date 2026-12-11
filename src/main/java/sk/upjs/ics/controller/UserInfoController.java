package sk.upjs.ics.controller;

import sk.upjs.ics.ui.ThemeManager;
import sk.upjs.ics.ui.WindowFrame;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Modality;
import sk.upjs.ics.model.User;
import sk.upjs.ics.ui.LanguageManager;

import java.io.IOException;
import java.util.Objects;
import java.util.Locale;
import java.util.function.Consumer;
import sk.upjs.ics.Factory;
import sk.upjs.ics.service.UserService;

public class UserInfoController {

    @FXML
    private Button themeButton;
    @FXML
    private Button becomeMusicianButton;
    @FXML
    private Button manageArtistsButton;

    @FXML
    private void initialize() {
        ThemeManager.bindToggle(themeButton);
    }

    @FXML
    private void handleToggleTheme() {
        ThemeManager.toggle();
    }


    @FXML private Label userIdLabel;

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
    private Consumer<User> onUserChanged;
    private final UserService userService = Factory.INSTANCE.getUserService();

    public void setOnUserChanged(Consumer<User> onUserChanged) {
        this.onUserChanged = onUserChanged;
    }

    public void setUser(User user) {
        this.user = Objects.requireNonNull(user, "user");
        userIdLabel.setText(user.getId() == null ? LanguageManager.text("account.notAvailable")
                : user.getId().toString());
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
        boolean musician = user.getRole() != null && user.getRole() != User.Role.LISTENER;
        becomeMusicianButton.setVisible(!musician);
        becomeMusicianButton.setManaged(!musician);
        manageArtistsButton.setVisible(musician);
        manageArtistsButton.setManaged(musician);
    }

    @FXML
    private void handleBecomeMusician() {
        if (user == null || user.getId() == null) return;
        try {
            user = userService.becomeArtist(user.getId());
            setUser(user);
            if (onUserChanged != null) onUserChanged.accept(user);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(LanguageManager.text("account.operationFailed"), sk.upjs.ics.ui.UiText.error(e));
        }
    }

    @FXML
    private void handleOpenArtistManagement() {
        if (user == null || user.getId() == null) return;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/ics/ArtistManagement.fxml"));
            loader.setResources(LanguageManager.getBundle());
            Parent view = loader.load();
            ArtistManagementController controller = loader.getController();
            controller.setUser(user);
            Stage stage = new Stage(StageStyle.UNDECORATED);
            stage.setTitle(LanguageManager.text("artist.management.title"));
            stage.setScene(WindowFrame.scene(stage, view));
            stage.initOwner(usernameLabel.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.show();
        } catch (IOException | RuntimeException e) {
            showError(LanguageManager.text("artist.management.failed"), sk.upjs.ics.ui.UiText.error(e));
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        WindowFrame.style(alert);
        LanguageManager.localizeAlertButtons(alert);
        alert.initOwner(usernameLabel.getScene().getWindow());
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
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
            mainStage.setScene(WindowFrame.scene(mainStage, loginView));
            mainStage.setTitle(LanguageManager.text("app.login.title"));
            infoStage.close();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            WindowFrame.style(alert);
            LanguageManager.localizeAlertButtons(alert);
            alert.initOwner(usernameLabel.getScene().getWindow());
            alert.setTitle(LanguageManager.text("account.logoutFailed"));
            alert.setHeaderText(LanguageManager.text("account.openLoginFailed"));
            alert.setContentText(sk.upjs.ics.ui.UiText.error(e));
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
