
package hu.travai.service;

import hu.travai.model.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class BudgetServiceTest {

    private BudgetService budgetService;
    private TravelPlan plan;

    @BeforeEach
    void setUp() {

        budgetService = new BudgetService();

        Destination destination =
                new Destination(
                        1,
                        "Vienna",
                        "Austria"
                );

        Trip trip = new Trip(
                1,
                1,
                destination,
                "Vienna weekend",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 12),
                2,
                BigDecimal.valueOf(200000)
        );

        plan = new TravelPlan(
                0,
                trip,
                ProfileType.BALANCED
        );

        plan.setAccommodation(
                new Accommodation(
                        1,
                        1,
                        "Test Hotel",
                        BigDecimal.valueOf(30000),
                        2
                )
        );

        plan.addTransportOption(
                new TransportOption(
                        1,
                        1,
                        "Train",
                        "TRAIN",
                        BigDecimal.valueOf(15000),
                        180
                )
        );

        ItineraryDay day = new ItineraryDay(
                0,
                trip.getStartDate(),
                480
        );

        day.addItem(
                new ItineraryItem(
                        0,
                        null,
                        "City tour",
                        LocalTime.of(9, 0),
                        LocalTime.of(11, 0),
                        BigDecimal.valueOf(20000)
                )
        );

        plan.addDay(day);

        plan.addExpense(
                new Expense(
                        0,
                        0,
                        new ExpenseCategory(1, "Food"),
                        "Meals",
                        BigDecimal.valueOf(10000),
                        null
                )
        );
    }

    @Test
    void accommodationCostShouldBeCorrect() {

        assertEquals(
                BigDecimal.valueOf(60000),
                budgetService
                        .calculateAccommodationCost(plan)
        );
    }

    @Test
    void transportCostShouldBeCorrect() {

        assertEquals(
                BigDecimal.valueOf(30000),
                budgetService
                        .calculateTransportCost(plan)
        );
    }

    @Test
    void activityCostShouldBeCorrect() {

        assertEquals(
                BigDecimal.valueOf(20000),
                budgetService
                        .calculateActivityCost(plan)
        );
    }

    @Test
    void additionalExpensesShouldBeCorrect() {

        assertEquals(
                BigDecimal.valueOf(10000),
                budgetService
                        .calculateAdditionalExpenses(plan)
        );
    }

    @Test
    void totalCostShouldBeCorrect() {

        assertEquals(
                BigDecimal.valueOf(120000),
                budgetService.calculateTotalCost(plan)
        );
    }

    @Test
    void remainingBudgetShouldBeCorrect() {

        assertEquals(
                BigDecimal.valueOf(80000),
                budgetService
                        .calculateRemainingBudget(plan)
        );
    }

    @Test
    void budgetUsageShouldBeCorrect() {

        assertEquals(
                new BigDecimal("60.00"),
                budgetService
                        .calculateBudgetUsage(plan)
        );
    }

    @Test
    void planShouldBeWithinBudget() {

        assertTrue(
                budgetService.isWithinBudget(plan)
        );
    }

    @Test
    void exceedingBudgetShouldBeDetected() {

        plan.getTrip().setBudget(
                BigDecimal.valueOf(100000)
        );

        assertFalse(
                budgetService.isWithinBudget(plan)
        );
    }

    @Test
    void exactBudgetShouldBeAccepted() {

        plan.getTrip().setBudget(
                BigDecimal.valueOf(120000)
        );

        assertTrue(
                budgetService.isWithinBudget(plan)
        );
    }

    @Test
    void noAccommodationShouldCostZero() {

        plan.setAccommodation(null);

        assertEquals(
                BigDecimal.ZERO,
                budgetService
                        .calculateAccommodationCost(plan)
        );
    }

    @Test
    void totalCostShouldBeUpdated() {

        budgetService.updateTotalCost(plan);

        assertEquals(
                BigDecimal.valueOf(120000),
                plan.getTotalCost()
        );
    }
}
