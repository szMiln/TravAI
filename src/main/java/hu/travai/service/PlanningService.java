
package hu.travai.service;

import hu.travai.dao.TravelDataDAO;
import hu.travai.dao.TripSettingsDAO;

import hu.travai.model.*;
import hu.travai.optimization.*;

import java.sql.SQLException;
import java.util.List;

public class PlanningService {

    private final AuthService authService;
    private final TripService tripService;

    private final TravelDataDAO travelDataDAO;
    private final TripSettingsDAO tripSettingsDAO;

    private final OptimizationService optimizationService;

    public PlanningService(
            AuthService authService,
            TripService tripService,
            TravelDataDAO travelDataDAO,
            TripSettingsDAO tripSettingsDAO,
            OptimizationService optimizationService
    ) {

        this.authService = authService;
        this.tripService = tripService;
        this.travelDataDAO = travelDataDAO;
        this.tripSettingsDAO = tripSettingsDAO;
        this.optimizationService = optimizationService;
    }

    public OptimizationResult generatePlans(
            long tripId
    ) throws SQLException {

        if (!authService.isLoggedIn()) {

            throw new IllegalStateException(
                    "User is not logged in."
            );
        }

        long userId =
                authService.getCurrentUser().getId();

        Trip trip = tripService
                .getTrip(tripId)
                .orElseThrow(() ->
                        new SecurityException(
                                "Trip not found or access denied."
                        )
                );

        long destinationId =
                trip.getDestination().getId();

        List<Attraction> attractions =
                travelDataDAO.findAttractions(
                        destinationId
                );

        List<Accommodation> accommodations =
                travelDataDAO.findAccommodations(
                        destinationId
                );

        List<TransportOption> transportOptions =
                travelDataDAO.findTransportOptions(
                        destinationId
                );

        List<Preference> preferences =
                tripSettingsDAO.findPreferences(
                        tripId,
                        userId
                );

        List<TravelConstraint> constraints =
                tripSettingsDAO.findConstraints(
                        tripId,
                        userId
                );

        PlanningData data = new PlanningData(
                trip,
                attractions,
                accommodations,
                transportOptions,
                preferences,
                constraints
        );

        return optimizationService.optimize(data);
    }
}
