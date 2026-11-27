
package hu.travai.service;

import hu.travai.config.DatabaseManager;
import hu.travai.dao.DestinationDAO;
import hu.travai.dao.TripDAO;
import hu.travai.dao.UserDAO;
import hu.travai.model.Trip;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class TripServiceTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private TripService tripService;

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

        authService = new AuthService(userDAO);

        tripService = new TripService(
                tripDAO,
                destinationDAO,
                authService
        );

        authService.register(
                "testuser",
                "test@example.com",
                "TestPassword123"
        );

        assertTrue(authService.login(
                "testuser",
                "TestPassword123"
        ));
    }

    private Trip createSampleTrip() throws Exception {

        Trip trip = new Trip();

        trip.setName("Weekend trip");

        trip.setDestination(
                tripService.getDestinations().getFirst()
        );

        trip.setStartDate(LocalDate.of(2027, 5, 10));
        trip.setEndDate(LocalDate.of(2027, 5, 12));

        trip.setTravelerCount(2);
        trip.setBudget(BigDecimal.valueOf(150000));

        return trip;
    }

    @Test
    void destinationsShouldBeAvailable() throws Exception {

        assertEquals(
                3,
                tripService.getDestinations().size()
        );
    }

    @Test
    void createTripShouldSucceed() throws Exception {

        Trip trip = createSampleTrip();

        assertTrue(tripService.createTrip(trip));
        assertTrue(trip.getId() > 0);
        assertEquals(1, tripService.getTrips().size());
    }

    @Test
    void tripShouldBeRetrievable() throws Exception {

        Trip trip = createSampleTrip();

        tripService.createTrip(trip);

        Trip savedTrip = tripService
                .getTrip(trip.getId())
                .orElseThrow();

        assertEquals(
                "Weekend trip",
                savedTrip.getName()
        );

        assertEquals(
                2,
                savedTrip.getTravelerCount()
        );

        assertEquals(
                BigDecimal.valueOf(150000),
                savedTrip.getBudget()
        );
    }

    @Test
    void updateTripShouldSucceed() throws Exception {

        Trip trip = createSampleTrip();

        tripService.createTrip(trip);

        trip.setName("Updated trip");
        trip.setBudget(BigDecimal.valueOf(200000));

        assertTrue(tripService.updateTrip(trip));

        Trip updated = tripService
                .getTrip(trip.getId())
                .orElseThrow();

        assertEquals("Updated trip", updated.getName());

        assertEquals(
                BigDecimal.valueOf(200000),
                updated.getBudget()
        );
    }

    @Test
    void deleteTripShouldSucceed() throws Exception {

        Trip trip = createSampleTrip();

        tripService.createTrip(trip);

        assertTrue(tripService.deleteTrip(trip.getId()));

        assertTrue(tripService.getTrips().isEmpty());
    }

    @Test
    void invalidDatesShouldFail() throws Exception {

        Trip trip = createSampleTrip();

        trip.setEndDate(
                trip.getStartDate().minusDays(1)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> tripService.createTrip(trip)
        );
    }

    @Test
    void invalidBudgetShouldFail() throws Exception {

        Trip trip = createSampleTrip();

        trip.setBudget(BigDecimal.ZERO);

        assertThrows(
                IllegalArgumentException.class,
                () -> tripService.createTrip(trip)
        );
    }

    @Test
    void invalidTravelerCountShouldFail() throws Exception {

        Trip trip = createSampleTrip();

        trip.setTravelerCount(0);

        assertThrows(
                IllegalArgumentException.class,
                () -> tripService.createTrip(trip)
        );
    }

    @Test
    void durationShouldBeCalculatedCorrectly()
            throws Exception {

        Trip trip = createSampleTrip();

        assertEquals(3, trip.getDurationDays());
        assertEquals(2, trip.getNumberOfNights());
    }

    @Test
    void totalBudgetShouldBeCalculatedCorrectly()
            throws Exception {

        Trip first = createSampleTrip();
        Trip second = createSampleTrip();

        second.setName("Second trip");
        second.setBudget(BigDecimal.valueOf(250000));

        tripService.createTrip(first);
        tripService.createTrip(second);

        assertEquals(
                BigDecimal.valueOf(400000),
                tripService.getTotalBudget()
        );
    }

    @Test
    void otherUsersShouldNotAccessTrip()
            throws Exception {

        Trip trip = createSampleTrip();

        tripService.createTrip(trip);

        authService.logout();

        authService.register(
                "otheruser",
                "other@example.com",
                "OtherPassword123"
        );

        assertTrue(authService.login(
                "otheruser",
                "OtherPassword123"
        ));

        assertTrue(tripService.getTrips().isEmpty());

        assertTrue(
                tripService.getTrip(trip.getId()).isEmpty()
        );

        trip.setName("Unauthorized update");

        assertFalse(tripService.updateTrip(trip));

        assertFalse(
                tripService.deleteTrip(trip.getId())
        );

        authService.logout();

        assertTrue(authService.login(
                "testuser",
                "TestPassword123"
        ));

        assertEquals(
                "Weekend trip",
                tripService.getTrip(trip.getId())
                        .orElseThrow()
                        .getName()
        );
    }

    @Test
    void unauthenticatedUserShouldBeRejected()
            throws Exception {

        authService.logout();

        assertThrows(
                IllegalStateException.class,
                () -> tripService.getTrips()
        );
    }
}
