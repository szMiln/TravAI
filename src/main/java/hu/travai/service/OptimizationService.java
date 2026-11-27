
package hu.travai.service;

import hu.travai.model.*;
import hu.travai.optimization.*;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

public class OptimizationService {

    private static final LocalTime DAY_START =
            LocalTime.of(9, 0);

    private static final LocalTime DAY_END =
            LocalTime.of(21, 0);

    private static final int MAX_TRIP_DAYS = 30;

    private final BudgetService budgetService;
    private final ValidationService validationService;

    public OptimizationService(
            BudgetService budgetService,
            ValidationService validationService
    ) {

        this.budgetService = budgetService;
        this.validationService = validationService;
    }

    public OptimizationResult optimize(
            PlanningData data
    ) {

        List<TravelPlan> plans = new ArrayList<>();
        List<String> messages = new ArrayList<>();

        Trip trip = data.trip();

        if (trip == null
                || trip.getDestination() == null
                || trip.getDurationDays() < 1
                || trip.getDurationDays() > MAX_TRIP_DAYS
                || trip.getTravelerCount() < 1
                || trip.getBudget() == null
                || trip.getBudget().signum() <= 0) {

            messages.add(
                    "Invalid trip data or unsupported trip duration."
            );

            return new OptimizationResult(
                    plans, messages
            );
        }

        PlanningRules rules;

        try {

            rules = PlanningRules.fromConstraints(
                    data.constraints()
            );

        } catch (IllegalArgumentException e) {

            messages.add(e.getMessage());

            return new OptimizationResult(
                    plans, messages
            );
        }

        long destinationId =
                trip.getDestination().getId();

        // Filter available attractions.

        List<Attraction> attractions =
                data.attractions().stream()

                        .filter(attraction ->
                                attraction.destinationId()
                                        == destinationId)

                        .filter(attraction ->
                                !rules.getExcludedAttractions()
                                        .contains(attraction.id()))

                        .toList();

        Set<Long> availableIds = new HashSet<>();

        for (Attraction attraction : attractions) {

            availableIds.add(attraction.id());
        }

        if (!availableIds.containsAll(
                rules.getMustVisitAttractions()
        )) {

            messages.add(
                    "One or more required attractions are unavailable."
            );

            return new OptimizationResult(
                    plans, messages
            );
        }

        // Find suitable accommodation options.

        List<Accommodation> accommodations =
                new ArrayList<>();

        if (trip.getNumberOfNights() > 0
                || rules.isAccommodationRequired()) {

            accommodations.addAll(
                    data.accommodations().stream()

                            .filter(accommodation ->
                                    accommodation.destinationId()
                                            == destinationId)

                            .filter(accommodation ->
                                    accommodation.canAccommodate(
                                            trip.getTravelerCount()
                                    ))

                            .toList()
            );

        } else {

            accommodations.add(null);
        }

        if (accommodations.isEmpty()) {

            messages.add(
                    "No suitable accommodation is available."
            );

            return new OptimizationResult(
                    plans, messages
            );
        }

        // Find suitable transport options.

        List<TransportOption> transportOptions =
                data.transportOptions().stream()

                        .filter(option ->
                                option.destinationId()
                                        == destinationId)

                        .filter(option ->
                                option.durationMinutes()
                                        <= rules.getMaxTransportMinutes())

                        .toList();

        if (transportOptions.isEmpty()) {

            messages.add(
                    "No suitable transport option is available."
            );

            return new OptimizationResult(
                    plans, messages
            );
        }

        Map<Long, Double> preferenceWeights =
                createPreferenceMap(
                        data.preferences()
                );

        // Generate the best discovered plan for each profile.

        for (ProfileType profile :
                ProfileType.values()) {

            TravelPlan bestPlan = null;

            for (Accommodation accommodation :
                    accommodations) {

                for (TransportOption transport :
                        transportOptions) {

                    // Try two mandatory attraction orderings.

                    for (int strategy = 0;
                         strategy < 2;
                         strategy++) {

                        TravelPlan candidate =
                                buildCandidate(
                                        data,
                                        profile,
                                        accommodation,
                                        transport,
                                        attractions,
                                        preferenceWeights,
                                        rules,
                                        strategy
                                );

                        if (candidate == null) {
                            continue;
                        }

                        if (bestPlan == null
                                || isBetter(
                                candidate,
                                bestPlan
                        )) {

                            bestPlan = candidate;
                        }
                    }
                }
            }

            if (bestPlan != null) {

                plans.add(bestPlan);

            } else {

                messages.add(
                        "No valid plan found for profile: "
                                + profile.name()
                );
            }
        }

        return new OptimizationResult(
                plans, messages
        );
    }

    private TravelPlan buildCandidate(
            PlanningData data,
            ProfileType profile,
            Accommodation accommodation,
            TransportOption transport,
            List<Attraction> attractions,
            Map<Long, Double> preferences,
            PlanningRules rules,
            int strategy
    ) {

        Trip trip = data.trip();

        TravelPlan plan = new TravelPlan(
                0,
                trip,
                profile
        );

        plan.setAccommodation(accommodation);
        plan.addTransportOption(transport);

        // Create an itinerary for every trip day.

        for (long i = 0;
             i < trip.getDurationDays();
             i++) {

            LocalDate date =
                    trip.getStartDate().plusDays(i);

            plan.addDay(
                    new ItineraryDay(
                            0,
                            date,
                            rules.getMaxDailyMinutes()
                    )
            );
        }

        if (!budgetService.isWithinBudget(plan)) {

            return null;
        }

        // Required attractions are scheduled first.

        List<Attraction> required =
                new ArrayList<>(
                        attractions.stream()

                                .filter(attraction ->
                                        rules.getMustVisitAttractions()
                                                .contains(attraction.id()))

                                .toList()
                );

        if (strategy == 0) {

            required.sort(
                    Comparator.comparing(
                            Attraction::closingTime
                    ).thenComparingLong(
                            Attraction::id
                    )
            );

        } else {

            required.sort(
                    Comparator.comparingInt(
                            Attraction::durationMinutes
                    ).reversed().thenComparingLong(
                            Attraction::id
                    )
            );
        }

        for (Attraction attraction : required) {

            if (!trySchedule(
                    plan, attraction, rules
            )) {

                return null;
            }
        }

        // Rank optional attractions.

        List<Attraction> optional =
                new ArrayList<>(
                        attractions.stream()

                                .filter(attraction ->
                                        !rules.getMustVisitAttractions()
                                                .contains(attraction.id()))

                                .toList()
                );

        optional.sort(
                Comparator.comparingDouble(
                        (Attraction attraction) ->
                                calculateAttractionPriority(
                                        attraction,
                                        trip,
                                        profile,
                                        preferences,
                                        rules
                                )
                ).reversed().thenComparingLong(
                        Attraction::id
                )
        );

        // Greedy selection of optional attractions.

        for (Attraction attraction : optional) {

            double previousScore =
                    calculateScore(
                            plan, preferences, rules
                    );

            ScheduledItem scheduled =
                    schedule(
                            plan, attraction, rules
                    );

            if (scheduled == null) {
                continue;
            }

            double newScore =
                    calculateScore(
                            plan, preferences, rules
                    );

            // Keep at least one activity whenever feasible.

            if (plan.getAttractionCount() > 1
                    && newScore < previousScore) {

                scheduled.day().removeItem(
                        scheduled.item()
                );
            }
        }

        // A trip with no sightseeing activities is
        // not considered useful by this optimizer.

        if (plan.getAttractionCount() == 0) {

            return null;
        }

        ValidationResult validation =
                validationService.validatePlan(
                        plan,
                        data.constraints()
                );

        if (!validation.isValid()) {

            return null;
        }

        plan.setScore(
                calculateScore(
                        plan, preferences, rules
                )
        );

        return plan;
    }

    private boolean trySchedule(
            TravelPlan plan,
            Attraction attraction,
            PlanningRules rules
    ) {

        return schedule(
                plan, attraction, rules
        ) != null;
    }

    private ScheduledItem schedule(
            TravelPlan plan,
            Attraction attraction,
            PlanningRules rules
    ) {

        BigDecimal cost =
                attraction.calculateCost(
                        plan.getTrip().getTravelerCount()
                );

        BigDecimal currentCost =
                budgetService.calculateTotalCost(plan);

        if (currentCost.add(cost).compareTo(
                plan.getTrip().getBudget()
        ) > 0) {

            return null;
        }

        // Look for a valid position on every day.

        for (ItineraryDay day : plan.getDays()) {

            List<ItineraryItem> items =
                    day.getItems();

            for (int position = 0;
                 position <= items.size();
                 position++) {

                int earliest =
                        DAY_START.toSecondOfDay() / 60;

                int latestEnd =
                        DAY_END.toSecondOfDay() / 60;

                // Time after the previous activity.

                if (position > 0) {

                    ItineraryItem previous =
                            items.get(position - 1);

                    earliest = Math.max(
                            earliest,
                            previous.endTime()
                                    .toSecondOfDay() / 60
                                    + rules.getMinTransferMinutes()
                    );
                }

                // Time before the next activity.

                if (position < items.size()) {

                    ItineraryItem next =
                            items.get(position);

                    latestEnd = Math.min(
                            latestEnd,
                            next.startTime()
                                    .toSecondOfDay() / 60
                                    - rules.getMinTransferMinutes()
                    );
                }

                earliest = Math.max(
                        earliest,
                        (attraction.openingTime()
                                .toSecondOfDay() + 59) / 60
                );

                latestEnd = Math.min(
                        latestEnd,
                        attraction.closingTime()
                                .toSecondOfDay() / 60
                );

                long endMinute =
                        (long) earliest
                                + attraction.durationMinutes();

                if (earliest >= latestEnd
                        || endMinute > latestEnd) {

                    continue;
                }

                LocalTime start =
                        LocalTime.ofSecondOfDay(
                                earliest * 60L
                        );

                LocalTime end =
                        LocalTime.ofSecondOfDay(
                                endMinute * 60L
                        );

                ItineraryItem item =
                        new ItineraryItem(
                                0,
                                attraction,
                                attraction.name(),
                                start,
                                end,
                                cost
                        );

                day.addItem(item);

                long dailyMinutes =
                        validationService
                                .calculateDailyMinutes(day);

                int dailyLimit = Math.min(
                        day.getAvailableMinutes(),
                        rules.getMaxDailyMinutes()
                );

                if (dailyMinutes <= dailyLimit
                        && !day.hasOverlaps()) {

                    return new ScheduledItem(
                            day, item
                    );
                }

                // Undo the insertion if it is invalid.

                day.removeItem(item);
            }
        }

        return null;
    }

    private double calculateAttractionPriority(
            Attraction attraction,
            Trip trip,
            ProfileType profile,
            Map<Long, Double> preferences,
            PlanningRules rules
    ) {

        BigDecimal cost =
                attraction.calculateCost(
                        trip.getTravelerCount()
                );

        double costScore = clamp(
                1.0 - ratio(
                        cost, trip.getBudget()
                )
        );

        double preferenceScore =
                preferences.getOrDefault(
                        attraction.category().id(),
                        0.5
                );

        double timeScore = clamp(
                attraction.durationMinutes()
                        / (double) rules.getMaxDailyMinutes()
        );

        double comfortScore = clamp(
                1.0 - timeScore
        );

        return profile.getCostWeight() * costScore
                + profile.getPreferenceWeight()
                * preferenceScore
                + profile.getTimeWeight()
                * timeScore
                + profile.getComfortWeight()
                * comfortScore;
    }

    public double calculateScore(
            TravelPlan plan,
            List<Preference> preferences,
            List<TravelConstraint> constraints
    ) {

        return calculateScore(
                plan,
                createPreferenceMap(preferences),
                PlanningRules.fromConstraints(
                        constraints
                )
        );
    }

    private double calculateScore(
            TravelPlan plan,
            Map<Long, Double> preferences,
            PlanningRules rules
    ) {

        ProfileType profile =
                plan.getProfileType();

        double costScore =
                calculateCostScore(plan);

        double preferenceScore =
                calculatePreferenceScore(
                        plan, preferences, rules
                );

        double timeScore =
                calculateTimeScore(plan, rules);

        double comfortScore =
                calculateComfortScore(
                        plan, rules
                );

        double result =
                profile.getCostWeight() * costScore
                        + profile.getPreferenceWeight()
                        * preferenceScore
                        + profile.getTimeWeight()
                        * timeScore
                        + profile.getComfortWeight()
                        * comfortScore;

        return clamp(result);
    }

    private double calculateCostScore(
            TravelPlan plan
    ) {

        return clamp(
                1.0 - ratio(
                        budgetService.calculateTotalCost(plan),
                        plan.getTrip().getBudget()
                )
        );
    }

    private double calculatePreferenceScore(
            TravelPlan plan,
            Map<Long, Double> preferences,
            PlanningRules rules
    ) {

        double weightedMinutes =
                plan.getDays().stream()

                        .flatMap(day ->
                                day.getItems().stream())

                        .filter(ItineraryItem::isAttraction)

                        .mapToDouble(item ->
                                item.getDurationMinutes()
                                        * preferences.getOrDefault(
                                        item.attraction()
                                                .category().id(),
                                        0.5
                                ))

                        .sum();

        long availableMinutes =
                plan.getDays().stream()

                        .mapToLong(day ->
                                Math.min(
                                        day.getAvailableMinutes(),
                                        rules.getMaxDailyMinutes()
                                ))

                        .sum();

        if (availableMinutes == 0) {
            return 0;
        }

        return clamp(
                weightedMinutes / availableMinutes
        );
    }

    private double calculateTimeScore(
            TravelPlan plan,
            PlanningRules rules
    ) {

        long activityMinutes =
                plan.getDays().stream()

                        .flatMap(day ->
                                day.getItems().stream())

                        .filter(ItineraryItem::isAttraction)

                        .mapToLong(
                                ItineraryItem::getDurationMinutes
                        )

                        .sum();

        long availableMinutes =
                plan.getDays().stream()

                        .mapToLong(day ->
                                Math.min(
                                        day.getAvailableMinutes(),
                                        rules.getMaxDailyMinutes()
                                ))

                        .sum();

        if (availableMinutes == 0) {
            return 0;
        }

        return clamp(
                activityMinutes
                        / (double) availableMinutes
        );
    }

    private double calculateComfortScore(
            TravelPlan plan,
            PlanningRules rules
    ) {

        long transportMinutes =
                plan.getTransportOptions().stream()

                        .mapToLong(
                                TransportOption::durationMinutes
                        )

                        .sum();

        double transportComfort =
                1.0 / (
                        1.0
                                + transportMinutes / 480.0
                );

        long availableMinutes =
                plan.getDays().stream()

                        .mapToLong(day ->
                                Math.min(
                                        day.getAvailableMinutes(),
                                        rules.getMaxDailyMinutes()
                                ))

                        .sum();

        long usedMinutes =
                plan.getDays().stream()

                        .mapToLong(
                                validationService
                                        ::calculateDailyMinutes
                        )

                        .sum();

        double relaxationScore =
                availableMinutes == 0
                        ? 0
                        : clamp(
                        1.0 - usedMinutes
                                / (double) availableMinutes
                );

        return clamp(
                transportComfort * 0.6
                        + relaxationScore * 0.4
        );
    }

    private Map<Long, Double> createPreferenceMap(
            List<Preference> preferences
    ) {

        Map<Long, Double> result =
                new HashMap<>();

        for (Preference preference : preferences) {

            result.put(
                    preference.category().id(),
                    preference.weight()
            );
        }

        return result;
    }

    public List<TravelPlan> rankPlans(
            List<TravelPlan> plans
    ) {

        return plans.stream()

                .sorted(
                        Comparator.comparingDouble(
                                TravelPlan::getScore
                        ).reversed().thenComparing(
                                TravelPlan::getTotalCost
                        )
                )

                .toList();
    }

    private boolean isBetter(
            TravelPlan candidate,
            TravelPlan current
    ) {

        int comparison = Double.compare(
                candidate.getScore(),
                current.getScore()
        );

        if (comparison != 0) {
            return comparison > 0;
        }

        return candidate.getTotalCost().compareTo(
                current.getTotalCost()
        ) < 0;
    }

    private double ratio(
            BigDecimal numerator,
            BigDecimal denominator
    ) {

        if (denominator.signum() <= 0) {
            return 0;
        }

        return numerator.divide(
                denominator,
                MathContext.DECIMAL64
        ).doubleValue();
    }

    private double clamp(double value) {

        return Math.max(
                0.0,
                Math.min(1.0, value)
        );
    }

    private record ScheduledItem(
            ItineraryDay day,
            ItineraryItem item
    ) {
    }
}
