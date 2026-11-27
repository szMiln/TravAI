
package hu.travai.service;

import hu.travai.config.DatabaseManager;
import hu.travai.dao.*;
import hu.travai.model.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TripSettingsServiceTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private TripService tripService;
    private TripSettingsService settingsService;

    private Trip trip;

    @BeforeEach
    void setUp() throws Exception {

        DatabaseManager databaseManager =
                new DatabaseManager(
                        tempDir.resolve("test.db")
                );

        databaseManager.initializeDatabase();

        authService = new AuthService(
                new UserDAO(databaseManager)
        );

        tripService = new TripService(
                new TripDAO(databaseManager),
                new DestinationDAO(databaseManager),
                authService
        );

        settingsService = new TripSettingsService(
                authService,
                tripService,
                new TravelDataDAO(databaseManager),
                new TripSettingsDAO(databaseManager)
        );

        assertTrue(authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        ));

        assertTrue(authService.login(
                "testuser",
                "TestPassword123"
        ));

        trip = new Trip(
                0,
                0,
                tripService.getDestinations().getFirst(),
                "Test trip",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 12),
                2,
                BigDecimal.valueOf(200000)
        );

        assertTrue(tripService.createTrip(trip));
    }

    @Test
    void settingsShouldBeSaved()
            throws Exception {

        AttractionCategory category =
                settingsService.getCategories().getFirst();

        Preference preference =
                new Preference(
                        0,
                        trip.getId(),
                        category,
                        0.8
                );

        TravelConstraint constraint =
                new TravelConstraint(
                        0,
                        trip.getId(),
                        ConstraintType.MAX_DAILY_MINUTES.name(),
                        "360"
                );

        settingsService.saveSettings(
                trip.getId(),
                List.of(preference),
                List.of(constraint)
        );

        assertEquals(
                0.8,
                settingsService
                        .getPreferences(trip.getId())
                        .getFirst()
                        .weight(),
                0.000001
        );

        assertEquals(
                "360",
                settingsService
                        .getConstraints(trip.getId())
                        .getFirst()
                        .value()
        );
    }

    @Test
    void unknownTripShouldBeRejected() {

        assertThrows(
                SecurityException.class,
                () -> settingsService.getPreferences(
                        999999
                )
        );
    }

    @Test
    void invalidCategoryShouldBeRejected() {

        Preference preference =
                new Preference(
                        0,
                        trip.getId(),
                        new AttractionCategory(
                                999999,
                                "Invalid category"
                        ),
                        0.5
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> settingsService.saveSettings(
                        trip.getId(),
                        List.of(preference),
                        List.of()
                )
        );
    }

    @Test
    void invalidAttractionShouldBeRejected() {

        TravelConstraint constraint =
                new TravelConstraint(
                        0,
                        trip.getId(),
                        ConstraintType.MUST_VISIT_ATTRACTION.name(),
                        "999999"
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> settingsService.saveSettings(
                        trip.getId(),
                        List.of(),
                        List.of(constraint)
                )
        );
    }

    @Test
    void invalidDailyLimitShouldBeRejected() {

        TravelConstraint constraint =
                new TravelConstraint(
                        0,
                        trip.getId(),
                        ConstraintType.MAX_DAILY_MINUTES.name(),
                        "-100"
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> settingsService.saveSettings(
                        trip.getId(),
                        List.of(),
                        List.of(constraint)
                )
        );
    }

    @Test
    void contradictoryConstraintsShouldBeRejected()
            throws Exception {

        long attractionId =
                settingsService
                        .getAttractions(trip.getId())
                        .getFirst()
                        .id();

        TravelConstraint required =
                new TravelConstraint(
                        0,
                        trip.getId(),
                        ConstraintType.MUST_VISIT_ATTRACTION.name(),
                        String.valueOf(attractionId)
                );

        TravelConstraint excluded =
                new TravelConstraint(
                        0,
                        trip.getId(),
                        ConstraintType.EXCLUDE_ATTRACTION.name(),
                        String.valueOf(attractionId)
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> settingsService.saveSettings(
                        trip.getId(),
                        List.of(),
                        List.of(required, excluded)
                )
        );
    }

    @Test
    void duplicatePreferencesShouldBeRejected()
            throws Exception {

        AttractionCategory category =
                settingsService.getCategories().getFirst();

        Preference first =
                new Preference(
                        0, trip.getId(), category, 0.5
                );

        Preference second =
                new Preference(
                        0, trip.getId(), category, 0.8
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> settingsService.saveSettings(
                        trip.getId(),
                        List.of(first, second),
                        List.of()
                )
        );
    }

    @Test
    void anotherUserShouldNotAccessSettings()
            throws Exception {

        authService.logout();

        assertTrue(authService.register(
                "otheruser",
                "other@example.com",
                "OtherPassword123"
        ));

        assertTrue(authService.login(
                "otheruser",
                "OtherPassword123"
        ));

        assertThrows(
                SecurityException.class,
                () -> settingsService.saveSettings(
                        trip.getId(),
                        List.of(),
                        List.of()
                )
        );
    }
}
