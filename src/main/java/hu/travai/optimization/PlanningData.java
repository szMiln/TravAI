
package hu.travai.optimization;

import hu.travai.model.*;

import java.util.List;

public record PlanningData(
        Trip trip,
        List<Attraction> attractions,
        List<Accommodation> accommodations,
        List<TransportOption> transportOptions,
        List<Preference> preferences,
        List<TravelConstraint> constraints
) {

    public PlanningData {

        attractions = List.copyOf(attractions);

        accommodations = List.copyOf(accommodations);

        transportOptions = List.copyOf(transportOptions);

        preferences = List.copyOf(preferences);

        constraints = List.copyOf(constraints);
    }
}
