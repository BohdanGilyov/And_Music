package sk.upjs.ics.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import sk.upjs.ics.model.User;

import java.io.IOException;
import java.util.Objects;

public class UserInfoController {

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
        roleLabel.setText(user.getRole() == null ? "Not set" : user.getRole().name());
        statusLabel.setText(user.isActive() ? "Active" : "Inactive");
        createdAtLabel.setText(user.getCreatedAt() == null
                ? "Not available"
                : user.getCreatedAt().toLocalDate().toString());
    }

    @FXML
    private void handleLogout() {
        try {
            Parent loginView = FXMLLoader.load(
                    getClass().getResource("/sk/upjs/ics/login.fxml"));
            Stage infoStage = (Stage) usernameLabel.getScene().getWindow();
            Stage mainStage = (Stage) infoStage.getOwner();
            mainStage.setScene(new Scene(loginView));
            mainStage.setTitle("Login - &Music");
            infoStage.close();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.initOwner(usernameLabel.getScene().getWindow());
            alert.setTitle("Logout failed");
            alert.setHeaderText("Could not open the login screen.");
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
        return value == null || value.isBlank() ? "Not provided" : value;
    }
}
