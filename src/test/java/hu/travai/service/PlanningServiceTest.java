
package hu.travai.service;

import hu.travai.config.DatabaseManager;
import hu.travai.dao.*;
import hu.travai.model.*;
import hu.travai.optimization.OptimizationResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PlanningServiceTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private TripService tripService;
    private PlanningService planningService;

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

        BudgetService budgetService =
                new BudgetService();

        ValidationService validationService =
                new ValidationService(
                        budgetService
                );

        OptimizationService optimizationService =
                new OptimizationService(
                        budgetService,
                        validationService
                );

        planningService = new PlanningService(
                authService,
                tripService,
                new TravelDataDAO(databaseManager),
                new TripSettingsDAO(databaseManager),
                optimizationService
        );

        assertTrue(
                authService.register(
                        "testuser",
                        "test@example.com",
                        "TestPassword123"
                )
        );

        assertTrue(
                authService.login(
                        "testuser",
                        "TestPassword123"
                )
        );
    }

    private Trip createTrip(
            Destination destination
    ) throws Exception {

        Trip trip = new Trip(
                0,
                0,
                destination,
                "Integration test",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 12),
                2,
                BigDecimal.valueOf(1000000)
        );

        assertTrue(
                tripService.createTrip(trip)
        );

        return trip;
    }

    @Test
    void plansShouldBeGeneratedFromDatabase()
            throws Exception {

        for (Destination destination :
                tripService.getDestinations()) {

            Trip trip = createTrip(destination);

            OptimizationResult result =
                    planningService.generatePlans(
                            trip.getId()
                    );

            assertTrue(
                    result.hasAllProfiles(),
                    destination.toString()
                            + ": "
                            + result.messages()
            );

            for (TravelPlan plan :
                    result.plans()) {

                assertTrue(plan.isValid());

                assertTrue(
                        plan.getAttractionCount() > 0
                );
            }
        }
    }

    @Test
    void unknownTripShouldBeRejected() {

        assertThrows(
                SecurityException.class,
                () -> planningService.generatePlans(
                        999999
                )
        );
    }

    @Test
    void unauthenticatedUserShouldBeRejected() {

        authService.logout();

        assertThrows(
                IllegalStateException.class,
                () -> planningService.generatePlans(1)
        );
    }

    @Test
    void anotherUsersTripShouldBeRejected()
            throws Exception {

        Trip trip = createTrip(
                tripService.getDestinations()
                        .getFirst()
        );

        authService.logout();

        assertTrue(
                authService.register(
                        "otheruser",
                        "other@example.com",
                        "OtherPassword123"
                )
        );

        assertTrue(
                authService.login(
                        "otheruser",
                        "OtherPassword123"
                )
        );

        assertThrows(
                SecurityException.class,
                () -> planningService.generatePlans(
                        trip.getId()
                )
        );
    }
}
