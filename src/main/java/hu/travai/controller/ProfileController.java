
package hu.travai.controller;

import hu.travai.model.User;
import hu.travai.service.AuthService;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;

import java.sql.SQLException;

public class ProfileController {

    @FXML private Label usernameLabel;
    @FXML private Label emailLabel;
    @FXML private Label roleLabel;
    @FXML private Label accountStatusLabel;

    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private Label statusLabel;

    private AuthService authService;

    public void initializeModule(
            AuthService authService
    ) {

        this.authService = authService;

        User user = authService.getCurrentUser();

        usernameLabel.setText(
                user.getUsername()
        );

        emailLabel.setText(
                user.getEmail()
        );

        roleLabel.setText(
                user.getRole().name()
        );

        accountStatusLabel.setText(
                user.isActive()
                        ? "Active"
                        : "Inactive"
        );

        accountStatusLabel.setStyle(
                user.isActive()
                        ? "-fx-text-fill: #4ade80;"
                        : "-fx-text-fill: #f87171;"
        );
    }

    @FXML
    private void handleChangePassword() {

        String currentPassword =
                currentPasswordField.getText();

        String newPassword =
                newPasswordField.getText();

        String confirmPassword =
                confirmPasswordField.getText();

        if (currentPassword.isBlank()
                || newPassword.isBlank()
                || confirmPassword.isBlank()) {

            showStatus(
                    "Please complete all password fields.",
                    false
            );

            return;
        }

        if (!newPassword.equals(confirmPassword)) {

            showStatus(
                    "New passwords do not match.",
                    false
            );

            return;
        }

        try {

            boolean changed =
                    authService.changePassword(
                            currentPassword,
                            newPassword
                    );

            if (!changed) {

                currentPasswordField.clear();

                showStatus(
                        "Current password is incorrect.",
                        false
                );

                return;
            }

            clearPasswordFields();

            showStatus(
                    "Password changed successfully.",
                    true
            );

        } catch (IllegalArgumentException
                 | IllegalStateException e) {

            showStatus(e.getMessage(), false);

        } catch (SQLException e) {

            showStatus(
                    "Unable to change password.",
                    false
            );

            e.printStackTrace();
        }
    }

    private void clearPasswordFields() {

        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
    }

    private void showStatus(
            String message,
            boolean success
    ) {

        statusLabel.setText(message);

        statusLabel.setStyle(
                success
                        ? "-fx-text-fill: #4ade80;"
                        : "-fx-text-fill: #f87171;"
        );
    }
}
