
package hu.travai.service;

import hu.travai.dao.TravelPlanDAO;
import hu.travai.model.*;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TravelPlanService {

    private final TravelPlanDAO travelPlanDAO;
    private final AuthService authService;
    private final TripService tripService;
    private final TripSettingsService settingsService;
    private final ValidationService validationService;
    private final OptimizationService optimizationService;

    public TravelPlanService(
            TravelPlanDAO travelPlanDAO,
            AuthService authService,
            TripService tripService,
            TripSettingsService settingsService,
            ValidationService validationService,
            OptimizationService optimizationService
    ) {

        this.travelPlanDAO = travelPlanDAO;
        this.authService = authService;
        this.tripService = tripService;
        this.settingsService = settingsService;
        this.validationService = validationService;
        this.optimizationService = optimizationService;
    }

    public long savePlan(
            TravelPlan plan
    ) throws SQLException {

        long userId = requireUserId();

        Objects.requireNonNull(plan);

        if (plan.getId() != 0) {

            throw new IllegalArgumentException(
                    "This plan has already been saved."
            );
        }

        Trip trip = requireTrip(
                plan.getTrip().getId()
        );

        if (!sameTripData(trip, plan.getTrip())) {

            throw new IllegalArgumentException(
                    "Trip data has changed. Generate a new plan."
            );
        }

        List<TravelConstraint> constraints =
                settingsService.getConstraints(
                        trip.getId()
                );

        List<Preference> preferences =
                settingsService.getPreferences(
                        trip.getId()
                );

        ValidationResult validation =
                validationService.validatePlan(
                        plan,
                        constraints
                );

        if (!validation.isValid()) {

            throw new IllegalArgumentException(
                    validation.getErrorMessage()
            );
        }

        plan.setScore(
                optimizationService.calculateScore(
                        plan,
                        preferences,
                        constraints
                )
        );

        return travelPlanDAO.save(
                plan,
                userId
        );
    }

    public List<TravelPlan> getPlans(
            long tripId
    ) throws SQLException {

        long userId = requireUserId();

        Trip trip = requireTrip(tripId);

        return travelPlanDAO.findByTrip(
                trip,
                userId
        );
    }

    public List<TravelPlan> getAllPlans()
            throws SQLException {

        long userId = requireUserId();

        List<TravelPlan> plans =
                new ArrayList<>();

        for (Trip trip : tripService.getTrips()) {

            plans.addAll(
                    travelPlanDAO.findByTrip(
                            trip,
                            userId
                    )
            );
        }

        plans.sort(
                java.util.Comparator
                        .comparingLong(
                                TravelPlan::getId
                        )
                        .reversed()
        );

        return plans;
    }

    public boolean deletePlan(
            long planId
    ) throws SQLException {

        return travelPlanDAO.delete(
                planId,
                requireUserId()
        );
    }

    public int countPlans()
            throws SQLException {

        return travelPlanDAO.countByUser(
                requireUserId()
        );
    }

    private Trip requireTrip(
            long tripId
    ) throws SQLException {

        return tripService.getTrip(tripId)
                .orElseThrow(() ->
                        new SecurityException(
                                "Trip access denied."
                        )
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

    private boolean sameTripData(
            Trip current,
            Trip original
    ) {

        return current.getDestination().getId()
                == original.getDestination().getId()

                && current.getStartDate().equals(
                original.getStartDate()
        )

                && current.getEndDate().equals(
                original.getEndDate()
        )

                && current.getTravelerCount()
                == original.getTravelerCount()

                && current.getBudget().compareTo(
                original.getBudget()
        ) == 0;
    }


    public TravelPlan getPlan(long planId)
            throws SQLException {

        return getAllPlans().stream()

                .filter(plan ->
                        plan.getId() == planId)

                .findFirst()

                .orElseThrow(() ->
                        new SecurityException(
                                "Plan not found or access denied."
                        )
                );
    }

    public ValidationResult revalidatePlan(
            long planId
    ) throws SQLException {

        long userId = requireUserId();

        TravelPlan plan = getPlan(planId);

        long tripId = plan.getTrip().getId();

        List<TravelConstraint> constraints =
                settingsService.getConstraints(tripId);

        List<Preference> preferences =
                settingsService.getPreferences(tripId);

        ValidationResult result =
                validationService.validatePlan(
                        plan, constraints
                );

        new BudgetService().updateTotalCost(plan);

        plan.setScore(
                result.isValid()
                        ? optimizationService.calculateScore(
                        plan,
                        preferences,
                        constraints
                )
                        : 0.0
        );

        plan.setValid(result.isValid());

        if (!travelPlanDAO.updateValidation(
                plan, userId
        )) {

            throw new SQLException(
                    "Unable to update plan validation."
            );
        }

        return result;
    }


    public void removeActivity(
            long planId,
            long itemId
    ) throws SQLException {

        long userId = requireUserId();

        TravelPlan plan = getPlan(planId);

        boolean removed = false;

        for (ItineraryDay day : plan.getDays()) {

            for (ItineraryItem item : day.getItems()) {

                if (item.id() == itemId) {

                    day.removeItem(item);

                    removed = true;

                    break;
                }
            }

            if (removed) {
                break;
            }
        }

        if (!removed) {

            throw new IllegalArgumentException(
                    "Activity not found."
            );
        }

        if (plan.getAttractionCount() == 0) {

            throw new IllegalArgumentException(
                    "At least one attraction must remain."
            );
        }

        long tripId = plan.getTrip().getId();

        List<TravelConstraint> constraints =
                settingsService.getConstraints(tripId);

        List<Preference> preferences =
                settingsService.getPreferences(tripId);

        ValidationResult validation =
                validationService.validatePlan(
                        plan, constraints
                );

        if (!validation.isValid()) {

            throw new IllegalArgumentException(
                    validation.getErrorMessage()
            );
        }

        plan.setScore(
                optimizationService.calculateScore(
                        plan,
                        preferences,
                        constraints
                )
        );

        travelPlanDAO.removeItineraryItem(
                itemId,
                plan,
                userId
        );
    }


}
