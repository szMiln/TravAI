
package hu.travai.service;

import hu.travai.model.*;
import hu.travai.optimization.PlanningRules;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ValidationService {

    private final BudgetService budgetService;

    public ValidationService(
            BudgetService budgetService
    ) {

        this.budgetService = budgetService;
    }

    public ValidationResult validatePlan(
            TravelPlan plan,
            List<TravelConstraint> constraints
    ) {

        List<String> errors = new ArrayList<>();

        plan.setValid(false);

        PlanningRules rules;

        try {

            rules = PlanningRules.fromConstraints(
                    constraints
            );

        } catch (IllegalArgumentException e) {

            errors.add(
                    "Invalid planning constraint: "
                            + e.getMessage()
            );

            return new ValidationResult(errors);
        }

        Trip trip = plan.getTrip();

        if (trip.getDestination() == null
                || trip.getDurationDays() <= 0
                || trip.getTravelerCount() <= 0
                || trip.getBudget() == null
                || trip.getBudget().signum() <= 0) {

            errors.add("Invalid trip data.");

            return new ValidationResult(errors);
        }

        validateBudget(plan, errors);

        validateAccommodation(plan, rules, errors);

        validateTransport(plan, rules, errors);

        validateDays(plan, rules, errors);

        validateConstraints(plan, rules, errors);

        budgetService.updateTotalCost(plan);

        ValidationResult result =
                new ValidationResult(errors);

        plan.setValid(result.isValid());

        return result;
    }

    public boolean validateBudget(
            TravelPlan plan
    ) {

        return budgetService.isWithinBudget(plan);
    }

    private void validateBudget(
            TravelPlan plan,
            List<String> errors
    ) {

        if (!validateBudget(plan)) {

            errors.add(
                    "Travel budget exceeded."
            );
        }
    }

    private void validateAccommodation(
            TravelPlan plan,
            PlanningRules rules,
            List<String> errors
    ) {

        Accommodation accommodation =
                plan.getAccommodation();

        if (accommodation == null) {

            if (rules.isAccommodationRequired()) {

                errors.add(
                        "Accommodation is required."
                );
            }

            return;
        }

        Trip trip = plan.getTrip();

        if (accommodation.destinationId()
                != trip.getDestination().getId()) {

            errors.add(
                    "Accommodation belongs to another destination."
            );
        }

        if (!accommodation.canAccommodate(
                trip.getTravelerCount()
        )) {

            errors.add(
                    "Accommodation capacity is insufficient."
            );
        }
    }

    private void validateTransport(
            TravelPlan plan,
            PlanningRules rules,
            List<String> errors
    ) {

        long totalTransportMinutes = 0;

        for (TransportOption option :
                plan.getTransportOptions()) {

            if (option.destinationId()
                    != plan.getTrip()
                    .getDestination().getId()) {

                errors.add(
                        "Invalid transport destination: "
                                + option.name()
                );
            }

            totalTransportMinutes +=
                    option.durationMinutes();
        }

        if (totalTransportMinutes
                > rules.getMaxTransportMinutes()) {

            errors.add(
                    "Maximum transport duration exceeded."
            );
        }
    }

    private void validateDays(
            TravelPlan plan,
            PlanningRules rules,
            List<String> errors
    ) {

        Trip trip = plan.getTrip();

        Set<LocalDate> scheduledDates =
                new HashSet<>();

        Set<Long> visitedAttractions =
                new HashSet<>();

        for (ItineraryDay day : plan.getDays()) {

            LocalDate date = day.getDate();

            if (!scheduledDates.add(date)) {

                errors.add(
                        "Duplicate itinerary date: "
                                + date
                );
            }

            if (date.isBefore(trip.getStartDate())
                    || date.isAfter(trip.getEndDate())) {

                errors.add(
                        "Itinerary date outside trip dates: "
                                + date
                );
            }

            int dailyLimit = Math.min(
                    day.getAvailableMinutes(),
                    rules.getMaxDailyMinutes()
            );

            if (calculateDailyMinutes(day)
                    > dailyLimit) {

                errors.add(
                        date
                                + ": Daily time limit exceeded."
                );
            }

            if (checkOverlaps(day)) {

                errors.add(
                        date
                                + ": Overlapping itinerary items."
                );
            }

            validateTransferTime(
                    day,
                    rules,
                    errors
            );

            for (ItineraryItem item :
                    day.getItems()) {

                if (item.isAttraction()) {

                    validateAttraction(
                            trip,
                            item,
                            visitedAttractions,
                            errors
                    );
                }
            }
        }

        if (scheduledDates.size()
                != trip.getDurationDays()) {

            errors.add(
                    "The itinerary must contain every trip day."
            );
        }
    }

    public long calculateDailyMinutes(
            ItineraryDay day
    ) {

        List<ItineraryItem> items =
                day.getItems();

        if (items.isEmpty()) {
            return 0;
        }

        return Duration.between(
                items.getFirst().startTime(),
                items.stream()
                        .map(ItineraryItem::endTime)
                        .max(java.time.LocalTime::compareTo)
                        .orElseThrow()
        ).toMinutes();
    }

    public boolean checkOverlaps(
            ItineraryDay day
    ) {

        return day.hasOverlaps();
    }

    private void validateAttraction(
            Trip trip,
            ItineraryItem item,
            Set<Long> visitedAttractions,
            List<String> errors
    ) {

        Attraction attraction =
                item.attraction();

        if (attraction.destinationId()
                != trip.getDestination().getId()) {

            errors.add(
                    "Invalid attraction destination: "
                            + attraction.name()
            );
        }

        if (!visitedAttractions.add(
                attraction.id()
        )) {

            errors.add(
                    "Duplicate attraction: "
                            + attraction.name()
            );
        }

        if (!validateOpeningHours(item)) {

            errors.add(
                    "Attraction outside opening hours: "
                            + attraction.name()
            );
        }

        if (item.getDurationMinutes()
                < attraction.durationMinutes()) {

            errors.add(
                    "Insufficient visit duration: "
                            + attraction.name()
            );
        }

        if (item.cost().compareTo(
                attraction.calculateCost(
                        trip.getTravelerCount()
                )
        ) != 0) {

            errors.add(
                    "Incorrect attraction cost: "
                            + attraction.name()
            );
        }
    }

    public boolean validateOpeningHours(
            ItineraryItem item
    ) {

        if (!item.isAttraction()) {
            return true;
        }

        Attraction attraction =
                item.attraction();

        return !item.startTime().isBefore(
                attraction.openingTime()
        )
                && !item.endTime().isAfter(
                attraction.closingTime()
        );
    }

    private void validateTransferTime(
            ItineraryDay day,
            PlanningRules rules,
            List<String> errors
    ) {

        List<ItineraryItem> attractions =
                day.getItems().stream()
                        .filter(ItineraryItem::isAttraction)
                        .toList();

        for (int i = 1;
             i < attractions.size();
             i++) {

            ItineraryItem previous =
                    attractions.get(i - 1);

            ItineraryItem current =
                    attractions.get(i);

            long transferMinutes =
                    Duration.between(
                            previous.endTime(),
                            current.startTime()
                    ).toMinutes();

            if (transferMinutes
                    < rules.getMinTransferMinutes()) {

                errors.add(
                        day.getDate()
                                + ": Insufficient transfer time between "
                                + previous.name()
                                + " and "
                                + current.name()
                );
            }
        }
    }

    private void validateConstraints(
            TravelPlan plan,
            PlanningRules rules,
            List<String> errors
    ) {

        Set<Long> visited = new HashSet<>();

        for (ItineraryDay day : plan.getDays()) {

            for (ItineraryItem item :
                    day.getItems()) {

                if (item.isAttraction()) {

                    visited.add(
                            item.attraction().id()
                    );
                }
            }
        }

        for (Long requiredId :
                rules.getMustVisitAttractions()) {

            if (!visited.contains(requiredId)) {

                errors.add(
                        "Required attraction is missing: "
                                + requiredId
                );
            }
        }

        for (Long excludedId :
                rules.getExcludedAttractions()) {

            if (visited.contains(excludedId)) {

                errors.add(
                        "Excluded attraction is present: "
                                + excludedId
                );
            }
        }
    }
}
