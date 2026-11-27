
package hu.travai.service;

import hu.travai.model.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class BudgetService {

    public BigDecimal calculateAccommodationCost(
            TravelPlan plan
    ) {

        Accommodation accommodation =
                plan.getAccommodation();

        if (accommodation == null) {
            return BigDecimal.ZERO;
        }

        return accommodation.calculateCost(
                plan.getTrip().getNumberOfNights()
        );
    }

    public BigDecimal calculateTransportCost(
            TravelPlan plan
    ) {

        int travelerCount =
                plan.getTrip().getTravelerCount();

        return plan.getTransportOptions().stream()
                .map(option ->
                        option.calculateCost(
                                travelerCount
                        ))
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    public BigDecimal calculateActivityCost(
            TravelPlan plan
    ) {

        return plan.getDays().stream()
                .map(ItineraryDay::getTotalCost)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    public BigDecimal calculateAdditionalExpenses(
            TravelPlan plan
    ) {

        return plan.getExpenses().stream()
                .map(Expense::estimatedAmount)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    public BigDecimal calculateTotalCost(
            TravelPlan plan
    ) {

        return calculateAccommodationCost(plan)
                .add(calculateTransportCost(plan))
                .add(calculateActivityCost(plan))
                .add(calculateAdditionalExpenses(plan));
    }

    public BigDecimal calculateRemainingBudget(
            TravelPlan plan
    ) {

        return plan.getTrip()
                .getBudget()
                .subtract(
                        calculateTotalCost(plan)
                );
    }

    public BigDecimal calculateBudgetUsage(
            TravelPlan plan
    ) {

        BigDecimal budget =
                plan.getTrip().getBudget();

        if (budget == null
                || budget.signum() <= 0) {

            throw new IllegalArgumentException(
                    "Budget must be positive."
            );
        }

        return calculateTotalCost(plan)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        budget,
                        2,
                        RoundingMode.HALF_UP
                );
    }

    public boolean isWithinBudget(
            TravelPlan plan
    ) {

        return calculateRemainingBudget(plan)
                .signum() >= 0;
    }

    public void updateTotalCost(
            TravelPlan plan
    ) {

        plan.setTotalCost(
                calculateTotalCost(plan)
        );
    }

    public BigDecimal calculateTrackedActualExpenses(
            TravelPlan plan
    ) {

        return plan.getExpenses().stream()
                .filter(Expense::hasActualAmount)
                .map(Expense::actualAmount)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }
}
