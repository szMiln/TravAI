
package hu.travai.service;

import hu.travai.dao.UserDAO;
import hu.travai.model.Role;
import hu.travai.model.User;
import hu.travai.security.PasswordUtil;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;

public class AuthService {

    private final UserDAO userDAO;
    private User currentUser;

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public boolean register(
            String username,
            String email,
            String password
    ) throws SQLException {

        if (username == null || email == null) {
            return false;
        }

        username = username.trim();
        email = email.trim().toLowerCase(Locale.ROOT);

        // Validate username.
        if (!username.matches("[a-zA-Z0-9_]{3,50}")) {
            return false;
        }

        // Validate email.
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || email.length() > 254) {
            return false;
        }

        // Validate password.
        if (!PasswordUtil.isValidPassword(password)) {
            return false;
        }

        // Check for existing username.
        if (userDAO.findByUsername(username).isPresent()) {
            return false;
        }

        // Check for existing email.
        if (userDAO.findByEmail(email).isPresent()) {
            return false;
        }

        User user = new User();

        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(
                PasswordUtil.hashPassword(password)
        );
        user.setRole(Role.USER);
        user.setActive(true);

        userDAO.insert(user);

        return true;
    }

    public boolean login(
            String username,
            String password
    ) throws SQLException {

        currentUser = null;

        if (username == null || password == null) {
            return false;
        }

        Optional<User> result =
                userDAO.findByUsername(username.trim());

        if (result.isEmpty()) {
            return false;
        }

        User user = result.get();

        if (!user.isActive()) {
            return false;
        }

        if (!PasswordUtil.verifyPassword(
                password,
                user.getPasswordHash()
        )) {
            return false;
        }

        currentUser = user;

        return true;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null
                && currentUser.isActive()
                && currentUser.getRole() == Role.ADMIN;
    }


    public boolean changePassword(
            String currentPassword,
            String newPassword
    ) throws SQLException {

        if (!isLoggedIn()) {

            throw new IllegalStateException(
                    "User is not logged in."
            );
        }

        if (currentPassword == null
                || currentPassword.isBlank()) {

            throw new IllegalArgumentException(
                    "Enter your current password."
            );
        }

        if (!PasswordUtil.isValidPassword(newPassword)) {

            throw new IllegalArgumentException(
                    "New password must contain at least "
                            + "8 characters and fit within "
                            + "the BCrypt password length limit."
            );
        }

        User user = userDAO.findById(
                getCurrentUser().getId()
        ).orElseThrow(() ->
                new IllegalStateException(
                        "User account not found."
                )
        );

        if (!user.isActive()) {

            throw new IllegalStateException(
                    "User account is inactive."
            );
        }

        if (!PasswordUtil.verifyPassword(
                currentPassword,
                user.getPasswordHash()
        )) {

            return false;
        }

        if (currentPassword.equals(newPassword)) {

            throw new IllegalArgumentException(
                    "The new password must be different."
            );
        }

        String newHash =
                PasswordUtil.hashPassword(newPassword);

        user.setPasswordHash(newHash);

        userDAO.update(user);

        getCurrentUser().setPasswordHash(newHash);

        return true;
    }

}
