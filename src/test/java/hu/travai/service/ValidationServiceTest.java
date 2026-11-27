
package hu.travai.service;

import hu.travai.model.*;
import hu.travai.optimization.PlanningRules;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValidationServiceTest {

    private ValidationService validationService;

    private TravelPlan plan;
    private ItineraryDay day;

    private Attraction museum;
    private Attraction palace;

    @BeforeEach
    void setUp() {

        validationService =
                new ValidationService(
                        new BudgetService()
                );

        Trip trip = new Trip(
                1,
                1,
                new Destination(
                        1,
                        "Vienna",
                        "Austria"
                ),
                "Vienna trip",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 10),
                2,
                BigDecimal.valueOf(100000)
        );

        plan = new TravelPlan(
                0,
                trip,
                ProfileType.BALANCED
        );

        museum = new Attraction(
                1,
                1,
                new AttractionCategory(1, "Museum"),
                "Museum",
                BigDecimal.valueOf(5000),
                120,
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        palace = new Attraction(
                2,
                1,
                new AttractionCategory(2, "History"),
                "Palace",
                BigDecimal.valueOf(8000),
                120,
                LocalTime.of(9, 0),
                LocalTime.of(18, 0)
        );

        day = new ItineraryDay(
                0,
                trip.getStartDate(),
                480
        );

        day.addItem(
                createItem(
                        museum,
                        LocalTime.of(9, 0)
                )
        );

        plan.addDay(day);
    }

    private ItineraryItem createItem(
            Attraction attraction,
            LocalTime start
    ) {

        return new ItineraryItem(
                0,
                attraction,
                attraction.name(),
                start,
                start.plusMinutes(
                        attraction.durationMinutes()
                ),
                attraction.calculateCost(
                        plan.getTrip().getTravelerCount()
                )
        );
    }

    private TravelConstraint constraint(
            ConstraintType type,
            String value
    ) {

        return new TravelConstraint(
                0,
                plan.getTrip().getId(),
                type.name(),
                value
        );
    }

    private ValidationResult validate(
            TravelConstraint... constraints
    ) {

        return validationService.validatePlan(
                plan,
                List.of(constraints)
        );
    }

    @Test
    void validPlanShouldBeAccepted() {

        assertTrue(validate().isValid());

        assertTrue(plan.isValid());

        assertEquals(
                BigDecimal.valueOf(10000),
                plan.getTotalCost()
        );
    }

    @Test
    void exceededBudgetShouldBeRejected() {

        plan.getTrip().setBudget(
                BigDecimal.valueOf(5000)
        );

        assertFalse(validate().isValid());

        assertFalse(plan.isValid());
    }

    @Test
    void openingHoursShouldBeValidated() {

        day.addItem(
                createItem(
                        palace,
                        LocalTime.of(17, 0)
                )
        );

        assertFalse(validate().isValid());
    }

    @Test
    void overlappingItemsShouldBeRejected() {

        day.addItem(
                createItem(
                        palace,
                        LocalTime.of(10, 0)
                )
        );

        assertTrue(day.hasOverlaps());

        assertFalse(validate().isValid());
    }

    @Test
    void sufficientTransferTimeShouldBeAccepted() {

        day.addItem(
                createItem(
                        palace,
                        LocalTime.of(11, 30)
                )
        );

        assertTrue(validate().isValid());
    }

    @Test
    void insufficientTransferTimeShouldBeRejected() {

        day.addItem(
                createItem(
                        palace,
                        LocalTime.of(11, 15)
                )
        );

        assertFalse(validate().isValid());
    }

    @Test
    void dailyLimitShouldBeValidated() {

        assertFalse(
                validate(
                        constraint(
                                ConstraintType.MAX_DAILY_MINUTES,
                                "60"
                        )
                ).isValid()
        );
    }

    @Test
    void missingRequiredAttractionShouldBeRejected() {

        assertFalse(
                validate(
                        constraint(
                                ConstraintType.MUST_VISIT_ATTRACTION,
                                "2"
                        )
                ).isValid()
        );
    }

    @Test
    void requiredAttractionShouldBeAccepted() {

        assertTrue(
                validate(
                        constraint(
                                ConstraintType.MUST_VISIT_ATTRACTION,
                                "1"
                        )
                ).isValid()
        );
    }

    @Test
    void excludedAttractionShouldBeRejected() {

        assertFalse(
                validate(
                        constraint(
                                ConstraintType.EXCLUDE_ATTRACTION,
                                "1"
                        )
                ).isValid()
        );
    }

    @Test
    void insufficientAccommodationCapacityShouldFail() {

        plan.setAccommodation(
                new Accommodation(
                        1,
                        1,
                        "Small room",
                        BigDecimal.valueOf(20000),
                        1
                )
        );

        assertFalse(validate().isValid());
    }

    @Test
    void missingRequiredAccommodationShouldFail() {

        assertFalse(
                validate(
                        constraint(
                                ConstraintType.REQUIRE_ACCOMMODATION,
                                "true"
                        )
                ).isValid()
        );
    }

    @Test
    void excessiveTransportDurationShouldFail() {

        plan.addTransportOption(
                new TransportOption(
                        1,
                        1,
                        "Train",
                        "TRAIN",
                        BigDecimal.valueOf(10000),
                        300
                )
        );

        assertFalse(
                validate(
                        constraint(
                                ConstraintType.MAX_TRANSPORT_MINUTES,
                                "180"
                        )
                ).isValid()
        );
    }

    @Test
    void incorrectDestinationShouldFail() {

        plan.addTransportOption(
                new TransportOption(
                        1,
                        999,
                        "Wrong destination",
                        "TRAIN",
                        BigDecimal.valueOf(5000),
                        120
                )
        );

        assertFalse(validate().isValid());
    }

    @Test
    void missingTripDayShouldFail() {

        plan.getTrip().setEndDate(
                plan.getTrip()
                        .getStartDate()
                        .plusDays(1)
        );

        assertFalse(validate().isValid());
    }

    @Test
    void duplicateAttractionShouldFail() {

        day.addItem(
                createItem(
                        museum,
                        LocalTime.of(12, 0)
                )
        );

        assertFalse(validate().isValid());
    }

    @Test
    void contradictoryConstraintsShouldFail() {

        assertFalse(
                validate(
                        constraint(
                                ConstraintType.MUST_VISIT_ATTRACTION,
                                "1"
                        ),
                        constraint(
                                ConstraintType.EXCLUDE_ATTRACTION,
                                "1"
                        )
                ).isValid()
        );
    }

    @Test
    void invalidConstraintValueShouldFail() {

        assertFalse(
                validate(
                        constraint(
                                ConstraintType.MAX_DAILY_MINUTES,
                                "-100"
                        )
                ).isValid()
        );
    }

    @Test
    void defaultRulesShouldBeCorrect() {

        PlanningRules rules =
                PlanningRules.fromConstraints(
                        List.of()
                );

        assertEquals(
                480,
                rules.getMaxDailyMinutes()
        );

        assertEquals(
                30,
                rules.getMinTransferMinutes()
        );

        assertFalse(
                rules.isAccommodationRequired()
        );
    }

    @Test
    void incorrectActivityCostShouldFail() {

        day.removeItem(day.getItems().getFirst());

        day.addItem(
                new ItineraryItem(
                        0,
                        museum,
                        museum.name(),
                        LocalTime.of(9, 0),
                        LocalTime.of(11, 0),
                        BigDecimal.ZERO
                )
        );

        assertFalse(validate().isValid());
    }
}
