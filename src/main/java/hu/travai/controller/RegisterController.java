
package hu.travai.controller;

import hu.travai.TravAIApplication;
import hu.travai.service.AuthService;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.SQLException;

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

        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword =
                confirmPasswordField.getText();

        statusLabel.setStyle("-fx-text-fill: #f87171;");

        if (username.isBlank()
                || email.isBlank()
                || password.isEmpty()
                || confirmPassword.isEmpty()) {

            statusLabel.setText("Please fill in all fields.");
            return;
        }

        if (!password.equals(confirmPassword)) {

            statusLabel.setText("Passwords do not match.");
            return;
        }

        if (!username.matches("[a-zA-Z0-9_]{3,50}")) {

            statusLabel.setText(
                    "Username must contain 3-50 letters, numbers or underscores."
            );
            return;
        }

        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || email.length() > 254) {

            statusLabel.setText(
                    "Please enter a valid email address."
            );
            return;
        }

        if (!hu.travai.security.PasswordUtil
                .isValidPassword(password)) {

            statusLabel.setText(
                    "Password must contain at least 8 characters and at most 72 UTF-8 bytes."
            );
            return;
        }

        try {

            if (authService.register(
                    username,
                    email,
                    password
            )) {

                statusLabel.setStyle(
                        "-fx-text-fill: #4ade80;"
                );

                statusLabel.setText(
                        "Account created successfully. You can now sign in."
                );

                usernameField.clear();
                emailField.clear();
                passwordField.clear();
                confirmPasswordField.clear();

            } else {

                statusLabel.setText(
                        "Username or email is already in use."
                );
            }

        } catch (SQLException e) {

            statusLabel.setText("Database error.");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleBackToLogin() {

        try {
            application.showLogin();
        } catch (Exception e) {
            statusLabel.setText("Unable to load login page.");
            e.printStackTrace();
        }
    }
}
