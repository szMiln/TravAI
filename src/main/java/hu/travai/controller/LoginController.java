
package hu.travai.controller;

import hu.travai.service.AuthService;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import hu.travai.TravAIApplication;

import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label statusLabel;

    private AuthService authService;
    private TravAIApplication application;

    public void setAuthService(AuthService authService) {
        this.authService = authService;
    }

    public void setApplication(TravAIApplication application) {
        this.application = application;
    }

    @FXML
    private void handleRegister() {

        try {
            application.showRegister();
        } catch (Exception e) {
            statusLabel.setText(
                    "Unable to load registration page."
            );
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLogin() {

        String username = usernameField.getText();
        String password = passwordField.getText();

        statusLabel.setStyle("-fx-text-fill: #f87171;");

        if (username.isBlank() || password.isEmpty()) {

            statusLabel.setText(
                    "Please enter your username and password."
            );

            return;
        }

        try {

            if (authService.login(username, password)) {

                application.showDashboard();

            } else {

                statusLabel.setText(
                        "Invalid username or password."
                );
            }

        } catch (SQLException e) {

            statusLabel.setText(
                    "Database connection error."
            );

            e.printStackTrace();

        } catch (Exception e) {

            authService.logout();

            statusLabel.setText(
                    "Unable to load dashboard."
            );

            e.printStackTrace();

        } finally {

            passwordField.clear();
        }
    }
}
