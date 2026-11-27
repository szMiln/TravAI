
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.*;
import hu.travai.service.AuthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TripSettingsDAOTest {

    @TempDir
    Path tempDir;

    private TripSettingsDAO settingsDAO;

    private long userId;
    private long tripId;

    private AttractionCategory category;

    @BeforeEach
    void setUp() throws Exception {

        DatabaseManager databaseManager =
                new DatabaseManager(
                        tempDir.resolve("test.db")
                );

        databaseManager.initializeDatabase();

        UserDAO userDAO =
                new UserDAO(databaseManager);

        TripDAO tripDAO =
                new TripDAO(databaseManager);

        DestinationDAO destinationDAO =
                new DestinationDAO(databaseManager);

        TravelDataDAO travelDataDAO =
                new TravelDataDAO(databaseManager);

        settingsDAO =
                new TripSettingsDAO(databaseManager);

        AuthService authService =
                new AuthService(userDAO);

        assertTrue(authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        ));

        assertTrue(authService.login(
                "testuser",
                "TestPassword123"
        ));

        userId = authService
                .getCurrentUser()
                .getId();

        Trip trip = new Trip(
                0,
                userId,
                destinationDAO.findAll().getFirst(),
                "Test trip",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 12),
                2,
                BigDecimal.valueOf(200000)
        );

        tripDAO.insert(trip);

        tripId = trip.getId();

        category = travelDataDAO
                .findCategories()
                .getFirst();
    }

    @Test
    void preferencesShouldBeSaved()
            throws Exception {

        Preference preference =
                new Preference(
                        0,
                        tripId,
                        category,
                        0.8
                );

        settingsDAO.saveSettings(
                tripId,
                userId,
                List.of(preference),
                List.of()
        );

        List<Preference> saved =
                settingsDAO.findPreferences(
                        tripId, userId
                );

        assertEquals(1, saved.size());

        assertEquals(
                0.8,
                saved.getFirst().weight(),
                0.000001
        );
    }

    @Test
    void constraintsShouldBeSaved()
            throws Exception {

        TravelConstraint constraint =
                new TravelConstraint(
                        0,
                        tripId,
                        ConstraintType
                                .MAX_DAILY_MINUTES
                                .name(),
                        "480"
                );

        settingsDAO.saveSettings(
                tripId,
                userId,
                List.of(),
                List.of(constraint)
        );

        List<TravelConstraint> saved =
                settingsDAO.findConstraints(
                        tripId, userId
                );

        assertEquals(1, saved.size());

        assertEquals(
                "480",
                saved.getFirst().value()
        );
    }

    @Test
    void settingsShouldBeReplaced()
            throws Exception {

        settingsDAO.saveSettings(
                tripId,
                userId,
                List.of(
                        new Preference(
                                0, tripId,
                                category, 0.8
                        )
                ),
                List.of()
        );

        settingsDAO.saveSettings(
                tripId,
                userId,
                List.of(
                        new Preference(
                                0, tripId,
                                category, 0.3
                        )
                ),
                List.of()
        );

        List<Preference> preferences =
                settingsDAO.findPreferences(
                        tripId, userId
                );

        assertEquals(1, preferences.size());

        assertEquals(
                0.3,
                preferences.getFirst().weight(),
                0.000001
        );
    }

    @Test
    void unauthorizedUserShouldBeRejected() {

        assertThrows(
                SecurityException.class,
                () -> settingsDAO.saveSettings(
                        tripId,
                        userId + 1000,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void settingsShouldNotBeVisibleToOtherUsers()
            throws Exception {

        settingsDAO.saveSettings(
                tripId,
                userId,
                List.of(
                        new Preference(
                                0, tripId,
                                category, 0.7
                        )
                ),
                List.of()
        );

        assertTrue(
                settingsDAO.findPreferences(
                        tripId,
                        userId + 1000
                ).isEmpty()
        );
    }

    @Test
    void failedSaveShouldRollback()
            throws Exception {

        settingsDAO.saveSettings(
                tripId,
                userId,
                List.of(
                        new Preference(
                                0, tripId,
                                category, 0.8
                        )
                ),
                List.of()
        );

        AttractionCategory invalidCategory =
                new AttractionCategory(
                        999999,
                        "Invalid category"
                );

        assertThrows(
                SQLException.class,
                () -> settingsDAO.saveSettings(
                        tripId,
                        userId,
                        List.of(
                                new Preference(
                                        0,
                                        tripId,
                                        invalidCategory,
                                        0.5
                                )
                        ),
                        List.of()
                )
        );

        List<Preference> saved =
                settingsDAO.findPreferences(
                        tripId, userId
                );

        assertEquals(1, saved.size());

        assertEquals(
                0.8,
                saved.getFirst().weight(),
                0.000001
        );
    }
}
