
package hu.travai.service;

import hu.travai.dao.DestinationDAO;
import hu.travai.dao.TripDAO;
import hu.travai.model.Destination;
import hu.travai.model.Trip;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class TripService {

    private final TripDAO tripDAO;
    private final DestinationDAO destinationDAO;
    private final AuthService authService;

    public TripService(
            TripDAO tripDAO,
            DestinationDAO destinationDAO,
            AuthService authService
    ) {
        this.tripDAO = tripDAO;
        this.destinationDAO = destinationDAO;
        this.authService = authService;
    }

    public boolean createTrip(Trip trip)
            throws SQLException {

        long userId = requireUserId();

        validateTrip(trip);

        trip.setUserId(userId);
        tripDAO.insert(trip);

        return true;
    }


    public boolean updateTrip(
            Trip trip
    ) throws SQLException {

        long userId = requireUserId();

        validateTrip(trip);

        Optional<Trip> existing =
                tripDAO.findById(
                        trip.getId(),
                        userId
                );

        if (existing.isEmpty()) {
            return false;
        }

        Trip original = existing.get();

        boolean planningDataChanged =

                original.getDestination().getId()
                        != trip.getDestination().getId()

                        || !original.getStartDate().equals(
                        trip.getStartDate()
                )

                        || !original.getEndDate().equals(
                        trip.getEndDate()
                )

                        || original.getTravelerCount()
                        != trip.getTravelerCount()

                        || original.getBudget().compareTo(
                        trip.getBudget()
                ) != 0;

        if (planningDataChanged
                && tripDAO.hasSavedPlans(
                trip.getId(),
                userId
        )) {

            throw new IllegalArgumentException(
                    "Delete the saved travel plans "
                            + "before changing the trip settings."
            );
        }

        trip.setUserId(userId);

        return tripDAO.update(trip);
    }

    public boolean deleteTrip(long tripId)
            throws SQLException {

        return tripDAO.delete(
                tripId,
                requireUserId()
        );
    }

    public Optional<Trip> getTrip(long tripId)
            throws SQLException {

        return tripDAO.findById(
                tripId,
                requireUserId()
        );
    }

    public List<Trip> getTrips() throws SQLException {

        return tripDAO.findByUserId(
                requireUserId()
        );
    }

    public List<Destination> getDestinations()
            throws SQLException {

        requireUserId();

        return destinationDAO.findAll();
    }

    public BigDecimal getTotalBudget()
            throws SQLException {

        return getTrips().stream()
                .map(Trip::getBudget)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    private long requireUserId() {

        if (!authService.isLoggedIn()) {
            throw new IllegalStateException(
                    "User is not logged in."
            );
        }

        return authService.getCurrentUser().getId();
    }

    private void validateTrip(Trip trip)
            throws SQLException {

        if (trip == null) {
            throw new IllegalArgumentException(
                    "Trip must not be null."
            );
        }

        if (trip.getName() == null
                || trip.getName().isBlank()
                || trip.getName().trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Trip name must contain 1-100 characters."
            );
        }

        if (trip.getDestination() == null
                || destinationDAO.findById(
                trip.getDestination().getId()
        ).isEmpty()) {

            throw new IllegalArgumentException(
                    "Please select a valid destination."
            );
        }

        if (trip.getStartDate() == null
                || trip.getEndDate() == null) {

            throw new IllegalArgumentException(
                    "Please select travel dates."
            );
        }

        if (trip.getEndDate().isBefore(
                trip.getStartDate()
        )) {

            throw new IllegalArgumentException(
                    "End date cannot be before start date."
            );
        }

        if (trip.getTravelerCount() < 1
                || trip.getTravelerCount() > 100) {

            throw new IllegalArgumentException(
                    "Traveler count must be between 1 and 100."
            );
        }

        if (trip.getBudget() == null
                || trip.getBudget().signum() <= 0) {

            throw new IllegalArgumentException(
                    "Budget must be greater than zero."
            );
        }

        try {
            trip.getBudget().longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Budget must be a whole HUF amount within the supported range."
            );
        }

        trip.setName(trip.getName().trim());
    }
}
