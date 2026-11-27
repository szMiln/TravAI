
package hu.travai.service;

import hu.travai.dao.TravelDataDAO;
import hu.travai.dao.TripSettingsDAO;
import hu.travai.model.*;
import hu.travai.optimization.PlanningRules;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Map;

public class TripSettingsService {

    private final AuthService authService;
    private final TripService tripService;
    private final TravelDataDAO travelDataDAO;
    private final TripSettingsDAO settingsDAO;

    public TripSettingsService(
            AuthService authService,
            TripService tripService,
            TravelDataDAO travelDataDAO,
            TripSettingsDAO settingsDAO
    ) {

        this.authService = authService;
        this.tripService = tripService;
        this.travelDataDAO = travelDataDAO;
        this.settingsDAO = settingsDAO;
    }

    private Trip requireTrip(long tripId)
            throws SQLException {

        return tripService.getTrip(tripId)
                .orElseThrow(() ->
                        new SecurityException(
                                "Trip access denied."
                        )
                );
    }

    private long getUserId() {

        if (!authService.isLoggedIn()) {
            throw new IllegalStateException(
                    "User is not logged in."
            );
        }

        return authService.getCurrentUser().getId();
    }

    public List<AttractionCategory> getCategories()
            throws SQLException {

        getUserId();

        return travelDataDAO.findCategories();
    }

    public List<Attraction> getAttractions(
            long tripId
    ) throws SQLException {

        Trip trip = requireTrip(tripId);

        return travelDataDAO.findAttractions(
                trip.getDestination().getId()
        );
    }

    public List<Preference> getPreferences(
            long tripId
    ) throws SQLException {

        requireTrip(tripId);

        return settingsDAO.findPreferences(
                tripId,
                getUserId()
        );
    }

    public List<TravelConstraint> getConstraints(
            long tripId
    ) throws SQLException {

        requireTrip(tripId);

        return settingsDAO.findConstraints(
                tripId,
                getUserId()
        );
    }

    public void saveSettings(
            long tripId,
            List<Preference> preferences,
            List<TravelConstraint> constraints
    ) throws SQLException {

        requireTrip(tripId);

        PlanningRules rules =
                PlanningRules.fromConstraints(
                        constraints
                );

        Set<Long> validCategoryIds =
                getCategories().stream()
                        .map(AttractionCategory::id)
                        .collect(Collectors.toSet());

        Set<Long> selectedCategories =
                new HashSet<>();

        for (Preference preference : preferences) {

            long categoryId =
                    preference.category().id();

            if (!validCategoryIds.contains(categoryId)) {

                throw new IllegalArgumentException(
                        "Invalid preference category."
                );
            }

            if (!selectedCategories.add(categoryId)) {

                throw new IllegalArgumentException(
                        "Duplicate preference category."
                );
            }
        }

        Set<Long> validAttractionIds =
                getAttractions(tripId).stream()
                        .map(Attraction::id)
                        .collect(Collectors.toSet());

        if (!validAttractionIds.containsAll(
                rules.getMustVisitAttractions()
        ) || !validAttractionIds.containsAll(
                rules.getExcludedAttractions()
        )) {

            throw new IllegalArgumentException(
                    "Invalid attraction constraint."
            );
        }

        Map<Long, Double> oldWeights =
                getPreferences(tripId).stream()
                        .collect(Collectors.toMap(
                                p -> p.category().id(),
                                Preference::weight
                        ));

        Map<Long, Double> newWeights =
                preferences.stream()
                        .collect(Collectors.toMap(
                                p -> p.category().id(),
                                Preference::weight
                        ));

        List<String> oldConstraints =
                getConstraints(tripId).stream()
                        .map(c -> c.type() + ":" + c.value())
                        .sorted()
                        .toList();

        List<String> newConstraints =
                constraints.stream()
                        .map(c -> c.type() + ":" + c.value())
                        .sorted()
                        .toList();

        if (oldWeights.equals(newWeights)
                && oldConstraints.equals(newConstraints)) {

            return;
        }

        settingsDAO.saveSettings(
                tripId,
                getUserId(),
                preferences,
                constraints
        );
    }
}
