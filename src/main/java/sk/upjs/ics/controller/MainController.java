package sk.upjs.ics.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import sk.upjs.ics.model.User;

import java.io.IOException;
import java.util.Objects;

public class MainController {

    @FXML
    private Text greetingLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Button logoutButton;

    private User user;

    public void setUser(User user) {
        this.user = Objects.requireNonNull(user, "user");
        String username = user.getUsername();
        greetingLabel.setText("Welcome, "
                + (username == null || username.isBlank() ? "listener" : username) + "!");
        roleLabel.setText(user.getRole() == null ? "USER" : user.getRole().name());
    }


    public User getUser() {
        return user;
    }

    @FXML
    private void handleLogout() {
        try {
            Parent loginView = FXMLLoader.load(
                    getClass().getResource("/sk/upjs/ics/Login.fxml"));
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(loginView));
            stage.setTitle("Login - &Music");
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Logout failed");
            alert.setHeaderText("Could not open the login screen.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
}