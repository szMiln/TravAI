
package hu.travai.optimization;

import hu.travai.model.ConstraintType;
import hu.travai.model.TravelConstraint;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PlanningRules {

    private int maxDailyMinutes = 480;
    private int minTransferMinutes = 30;
    private int maxTransportMinutes = Integer.MAX_VALUE;

    private boolean requireAccommodation = false;

    private final Set<Long> mustVisitAttractions =
            new HashSet<>();

    private final Set<Long> excludedAttractions =
            new HashSet<>();

    private PlanningRules() {
    }

    public static PlanningRules fromConstraints(
            List<TravelConstraint> constraints
    ) {

        PlanningRules rules = new PlanningRules();

        Set<ConstraintType> processed =
                new HashSet<>();

        for (TravelConstraint constraint : constraints) {

            ConstraintType type =
                    ConstraintType.valueOf(
                            constraint.type()
                    );

            String value = constraint.value().trim();

            if (type != ConstraintType.MUST_VISIT_ATTRACTION
                    && type != ConstraintType.EXCLUDE_ATTRACTION
                    && !processed.add(type)) {

                throw new IllegalArgumentException(
                        "Duplicate constraint: " + type
                );
            }

            switch (type) {

                case MAX_DAILY_MINUTES ->
                        rules.maxDailyMinutes =
                                parseInt(value, 1, 1440);

                case MIN_TRANSFER_MINUTES ->
                        rules.minTransferMinutes =
                                parseInt(value, 0, 1440);

                case MAX_TRANSPORT_MINUTES ->
                        rules.maxTransportMinutes =
                                parseInt(
                                        value,
                                        1,
                                        Integer.MAX_VALUE
                                );

                case REQUIRE_ACCOMMODATION -> {

                    if (!value.equalsIgnoreCase("true")
                            && !value.equalsIgnoreCase("false")) {

                        throw new IllegalArgumentException(
                                "Invalid boolean constraint."
                        );
                    }

                    rules.requireAccommodation =
                            Boolean.parseBoolean(value);
                }

                case MUST_VISIT_ATTRACTION ->
                        rules.mustVisitAttractions.add(
                                parseId(value)
                        );

                case EXCLUDE_ATTRACTION ->
                        rules.excludedAttractions.add(
                                parseId(value)
                        );
            }
        }

        for (Long attractionId :
                rules.mustVisitAttractions) {

            if (rules.excludedAttractions
                    .contains(attractionId)) {

                throw new IllegalArgumentException(
                        "An attraction cannot be required "
                                + "and excluded at the same time."
                );
            }
        }

        return rules;
    }

    private static int parseInt(
            String value,
            int minimum,
            int maximum
    ) {

        int result = Integer.parseInt(value);

        if (result < minimum || result > maximum) {

            throw new IllegalArgumentException(
                    "Constraint value out of range: "
                            + value
            );
        }

        return result;
    }

    private static long parseId(String value) {

        long id = Long.parseLong(value);

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "Invalid attraction ID."
            );
        }

        return id;
    }

    public int getMaxDailyMinutes() {
        return maxDailyMinutes;
    }

    public int getMinTransferMinutes() {
        return minTransferMinutes;
    }

    public int getMaxTransportMinutes() {
        return maxTransportMinutes;
    }

    public boolean isAccommodationRequired() {
        return requireAccommodation;
    }

    public Set<Long> getMustVisitAttractions() {
        return Set.copyOf(mustVisitAttractions);
    }

    public Set<Long> getExcludedAttractions() {
        return Set.copyOf(excludedAttractions);
    }
}
