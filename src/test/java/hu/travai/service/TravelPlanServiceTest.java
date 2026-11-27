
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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TravelPlanServiceTest {

    @TempDir
    Path tempDir;

    private DatabaseManager databaseManager;

    private AuthService authService;
    private TripService tripService;
    private TripSettingsService settingsService;
    private PlanningService planningService;
    private TravelPlanService travelPlanService;

    private Trip trip;
    private TravelPlan plan;

    @BeforeEach
    void setUp() throws Exception {

        databaseManager = new DatabaseManager(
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

        TravelDataDAO travelDataDAO =
                new TravelDataDAO(databaseManager);

        TripSettingsDAO settingsDAO =
                new TripSettingsDAO(databaseManager);

        BudgetService budgetService =
                new BudgetService();

        ValidationService validationService =
                new ValidationService(budgetService);

        OptimizationService optimizationService =
                new OptimizationService(
                        budgetService,
                        validationService
                );

        settingsService = new TripSettingsService(
                authService,
                tripService,
                travelDataDAO,
                settingsDAO
        );

        planningService = new PlanningService(
                authService,
                tripService,
                travelDataDAO,
                settingsDAO,
                optimizationService
        );

        travelPlanService = new TravelPlanService(
                new TravelPlanDAO(databaseManager),
                authService,
                tripService,
                settingsService,
                validationService,
                optimizationService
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
                "Saved plan test",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 12),
                2,
                BigDecimal.valueOf(1000000)
        );

        assertTrue(tripService.createTrip(trip));

        OptimizationResult result =
                planningService.generatePlans(
                        trip.getId()
                );

        assertTrue(result.hasAllProfiles());

        plan = result.plans().getFirst();
    }

    @Test
    void planShouldBeSaved()
            throws Exception {

        long id = travelPlanService.savePlan(plan);

        assertTrue(id > 0);

        assertEquals(id, plan.getId());

        assertEquals(
                1,
                travelPlanService.countPlans()
        );
    }

    @Test
    void savedPlanShouldBeLoaded()
            throws Exception {

        travelPlanService.savePlan(plan);

        List<TravelPlan> plans =
                travelPlanService.getPlans(
                        trip.getId()
                );

        assertEquals(1, plans.size());

        TravelPlan loaded = plans.getFirst();

        assertEquals(
                plan.getProfileType(),
                loaded.getProfileType()
        );

        assertEquals(
                plan.getTotalCost(),
                loaded.getTotalCost()
        );

        assertEquals(
                plan.getScore(),
                loaded.getScore(),
                0.000001
        );

        assertTrue(loaded.isValid());
    }

    @Test
    void completeItineraryShouldBeLoaded()
            throws Exception {

        travelPlanService.savePlan(plan);

        TravelPlan loaded =
                travelPlanService
                        .getAllPlans()
                        .getFirst();

        assertEquals(
                plan.getDays().size(),
                loaded.getDays().size()
        );

        assertEquals(
                plan.getAttractionCount(),
                loaded.getAttractionCount()
        );

        assertEquals(
                plan.getAccommodation(),
                loaded.getAccommodation()
        );

        assertEquals(
                plan.getTransportOptions(),
                loaded.getTransportOptions()
        );

        for (int i = 0;
             i < plan.getDays().size();
             i++) {

            ItineraryDay original =
                    plan.getDays().get(i);

            ItineraryDay saved =
                    loaded.getDays().get(i);

            assertEquals(
                    original.getDate(),
                    saved.getDate()
            );

            assertEquals(
                    original.getTotalCost(),
                    saved.getTotalCost()
            );

            assertEquals(
                    original.getItems().size(),
                    saved.getItems().size()
            );

            for (int j = 0;
                 j < original.getItems().size();
                 j++) {

                ItineraryItem first =
                        original.getItems().get(j);

                ItineraryItem second =
                        saved.getItems().get(j);

                assertEquals(
                        first.name(),
                        second.name()
                );

                assertEquals(
                        first.startTime(),
                        second.startTime()
                );

                assertEquals(
                        first.endTime(),
                        second.endTime()
                );

                assertEquals(
                        first.attraction(),
                        second.attraction()
                );

                assertEquals(
                        first.cost(),
                        second.cost()
                );
            }
        }
    }

    @Test
    void duplicateSaveShouldBeRejected()
            throws Exception {

        travelPlanService.savePlan(plan);

        assertThrows(
                IllegalArgumentException.class,
                () -> travelPlanService.savePlan(plan)
        );

        assertEquals(
                1,
                travelPlanService.countPlans()
        );
    }

    @Test
    void planShouldBeDeleted()
            throws Exception {

        long id = travelPlanService.savePlan(plan);

        assertTrue(
                travelPlanService.deletePlan(id)
        );

        assertEquals(
                0,
                travelPlanService.countPlans()
        );

        assertTrue(
                tripService.getTrip(
                        trip.getId()
                ).isPresent()
        );
    }

    @Test
    void deletingPlanShouldCascade()
            throws Exception {

        long id = travelPlanService.savePlan(plan);

        assertTrue(countRows("itinerary_days") > 0);

        assertTrue(countRows("itinerary_items") > 0);

        assertTrue(
                travelPlanService.deletePlan(id)
        );

        assertEquals(
                0,
                countRows("itinerary_days")
        );

        assertEquals(
                0,
                countRows("itinerary_items")
        );

        assertEquals(
                0,
                countRows("plan_transport_options")
        );

        assertEquals(
                0,
                countRows("expenses")
        );
    }

    @Test
    void otherUsersShouldNotAccessPlans()
            throws Exception {

        long id = travelPlanService.savePlan(plan);

        loginAsAnotherUser();

        assertTrue(
                travelPlanService.getAllPlans()
                        .isEmpty()
        );

        assertEquals(
                0,
                travelPlanService.countPlans()
        );

        assertFalse(
                travelPlanService.deletePlan(id)
        );

        assertThrows(
                SecurityException.class,
                () -> travelPlanService.getPlans(
                        trip.getId()
                )
        );
    }

    @Test
    void otherUsersShouldNotSavePlans()
            throws Exception {

        loginAsAnotherUser();

        assertThrows(
                SecurityException.class,
                () -> travelPlanService.savePlan(plan)
        );
    }

    @Test
    void unauthenticatedUserShouldBeRejected() {

        authService.logout();

        assertThrows(
                IllegalStateException.class,
                () -> travelPlanService.getAllPlans()
        );

        assertThrows(
                IllegalStateException.class,
                () -> travelPlanService.savePlan(plan)
        );
    }

    @Test
    void changedTripShouldRejectOldPlan()
            throws Exception {

        Trip updated =
                tripService.getTrip(trip.getId())
                        .orElseThrow();

        updated.setBudget(
                BigDecimal.valueOf(900000)
        );

        assertTrue(
                tripService.updateTrip(updated)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> travelPlanService.savePlan(plan)
        );
    }

    @Test
    void savedPlansShouldProtectTrip()
            throws Exception {

        travelPlanService.savePlan(plan);

        Trip updated =
                tripService.getTrip(trip.getId())
                        .orElseThrow();

        updated.setTravelerCount(3);

        assertThrows(
                IllegalArgumentException.class,
                () -> tripService.updateTrip(updated)
        );
    }

    @Test
    void changedConstraintsShouldInvalidatePlans()
            throws Exception {

        travelPlanService.savePlan(plan);

        settingsService.saveSettings(
                trip.getId(),
                List.of(),
                List.of(
                        new TravelConstraint(
                                0,
                                trip.getId(),
                                ConstraintType
                                        .MAX_DAILY_MINUTES
                                        .name(),
                                "360"
                        )
                )
        );

        TravelPlan loaded =
                travelPlanService.getAllPlans()
                        .getFirst();

        assertFalse(loaded.isValid());
    }

    @Test
    void unchangedSettingsShouldKeepPlanValid()
            throws Exception {

        AttractionCategory category =
                settingsService.getCategories()
                        .getFirst();

        List<Preference> preferences =
                List.of(
                        new Preference(
                                0,
                                trip.getId(),
                                category,
                                0.8
                        )
                );

        settingsService.saveSettings(
                trip.getId(),
                preferences,
                List.of()
        );

        plan = planningService
                .generatePlans(trip.getId())
                .plans()
                .getFirst();

        travelPlanService.savePlan(plan);

        settingsService.saveSettings(
                trip.getId(),
                preferences,
                List.of()
        );

        assertTrue(
                travelPlanService.getAllPlans()
                        .getFirst()
                        .isValid()
        );
    }

    @Test
    void failedSaveShouldRollback()
            throws Exception {

        plan.addExpense(
                new Expense(
                        0,
                        0,
                        new ExpenseCategory(
                                999999,
                                "Invalid category"
                        ),
                        "Invalid expense",
                        BigDecimal.valueOf(100),
                        null
                )
        );

        assertThrows(
                SQLException.class,
                () -> travelPlanService.savePlan(plan)
        );

        assertEquals(
                0,
                countRows("travel_plans")
        );

        assertEquals(
                0,
                countRows("itinerary_days")
        );

        assertEquals(
                0,
                countRows("itinerary_items")
        );

        assertEquals(
                0,
                countRows("plan_transport_options")
        );

        assertEquals(0, plan.getId());
    }

    private void loginAsAnotherUser()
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
    }

    private int countRows(String table)
            throws SQLException {

        String sql =
                "SELECT COUNT(*) FROM " + table;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()
        ) {

            return result.next()
                    ? result.getInt(1)
                    : 0;
        }
    }
}
