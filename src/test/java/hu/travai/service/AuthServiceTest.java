
package hu.travai.service;

import hu.travai.config.DatabaseManager;
import hu.travai.dao.UserDAO;
import hu.travai.model.Role;
import hu.travai.model.User;
import hu.travai.security.PasswordUtil;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    private UserDAO userDAO;
    private AuthService authService;

    @BeforeEach
    void setUp() throws Exception {

        DatabaseManager databaseManager =
                new DatabaseManager(
                        tempDir.resolve("test.db")
                );

        databaseManager.initializeDatabase();

        userDAO = new UserDAO(databaseManager);
        authService = new AuthService(userDAO);
    }

    @Test
    void registrationShouldSucceed() throws Exception {

        assertTrue(authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        ));

        assertTrue(
                userDAO.findByUsername("testuser").isPresent()
        );
    }

    @Test
    void duplicateUsernameShouldFail() throws Exception {

        assertTrue(authService.register(
                "testuser",
                "first@example.com",
                "TestPassword123"
        ));

        assertFalse(authService.register(
                "testuser",
                "second@example.com",
                "TestPassword123"
        ));
    }

    @Test
    void duplicateEmailShouldFail() throws Exception {

        assertTrue(authService.register(
                "firstuser",
                "test@example.com",
                "TestPassword123"
        ));

        assertFalse(authService.register(
                "seconduser",
                "test@example.com",
                "TestPassword123"
        ));
    }

    @Test
    void invalidPasswordShouldFail() throws Exception {

        assertFalse(authService.register(
                "testuser",
                "test@example.com",
                "123"
        ));
    }

    @Test
    void invalidEmailShouldFail() throws Exception {

        assertFalse(authService.register(
                "testuser",
                "invalid-email",
                "TestPassword123"
        ));
    }

    @Test
    void loginShouldSucceed() throws Exception {

        authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        );

        assertTrue(authService.login(
                "testuser",
                "TestPassword123"
        ));

        assertTrue(authService.isLoggedIn());

        assertEquals(
                "testuser",
                authService.getCurrentUser().getUsername()
        );
    }

    @Test
    void incorrectPasswordShouldFail() throws Exception {

        authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        );

        assertFalse(authService.login(
                "testuser",
                "WrongPassword"
        ));

        assertFalse(authService.isLoggedIn());
    }

    @Test
    void logoutShouldClearSession() throws Exception {

        authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        );

        authService.login(
                "testuser",
                "TestPassword123"
        );

        authService.logout();

        assertFalse(authService.isLoggedIn());
        assertNull(authService.getCurrentUser());
    }

    @Test
    void regularUserShouldNotBeAdmin() throws Exception {

        authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        );

        authService.login(
                "testuser",
                "TestPassword123"
        );

        assertFalse(authService.isAdmin());
    }

    @Test
    void administratorShouldHaveAdminRole() throws Exception {

        User admin = new User();

        admin.setUsername("admin");
        admin.setEmail("admin@example.com");
        admin.setPasswordHash(
                PasswordUtil.hashPassword("AdminPassword123")
        );
        admin.setRole(Role.ADMIN);
        admin.setActive(true);

        userDAO.insert(admin);

        assertTrue(authService.login(
                "admin",
                "AdminPassword123"
        ));

        assertTrue(authService.isAdmin());
    }

    @Test
    void inactiveUserShouldNotLogin() throws Exception {

        authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        );

        User user = userDAO
                .findByUsername("testuser")
                .orElseThrow();

        user.setActive(false);
        userDAO.update(user);

        assertFalse(authService.login(
                "testuser",
                "TestPassword123"
        ));
    }

    @Test
    void passwordShouldBeStoredAsHash() throws Exception {

        String password = "TestPassword123";

        authService.register(
                "testuser",
                "test@example.com",
                password
        );

        User user = userDAO
                .findByUsername("testuser")
                .orElseThrow();

        assertNotEquals(
                password,
                user.getPasswordHash()
        );

        assertTrue(PasswordUtil.verifyPassword(
                password,
                user.getPasswordHash()
        ));
    }
}
