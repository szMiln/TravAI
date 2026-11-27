
package hu.travai.service;

import hu.travai.model.*;
import hu.travai.optimization.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class OptimizationServiceTest {

    private OptimizationService optimizationService;
    private ValidationService validationService;

    private Trip trip;

    private List<Attraction> attractions;
    private List<Accommodation> accommodations;
    private List<TransportOption> transports;
    private List<Preference> preferences;

    @BeforeEach
    void setUp() {

        BudgetService budgetService =
                new BudgetService();

        validationService =
                new ValidationService(
                        budgetService
                );

        optimizationService =
                new OptimizationService(
                        budgetService,
                        validationService
                );

        trip = new Trip(
                1,
                1,
                new Destination(
                        1,
                        "Vienna",
                        "Austria"
                ),
                "Vienna trip",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 12),
                2,
                BigDecimal.valueOf(200000)
        );

        AttractionCategory museum =
                new AttractionCategory(
                        1, "Museum"
                );

        AttractionCategory history =
                new AttractionCategory(
                        2, "History"
                );

        AttractionCategory nature =
                new AttractionCategory(
                        3, "Nature"
                );

        attractions = List.of(

                new Attraction(
                        1, 1, museum,
                        "Museum",
                        BigDecimal.valueOf(5000),
                        120,
                        LocalTime.of(9, 0),
                        LocalTime.of(17, 0)
                ),

                new Attraction(
                        2, 1, history,
                        "Palace",
                        BigDecimal.valueOf(8000),
                        180,
                        LocalTime.of(10, 0),
                        LocalTime.of(18, 0)
                ),

                new Attraction(
                        3, 1, nature,
                        "City park",
                        BigDecimal.ZERO,
                        120,
                        LocalTime.of(8, 0),
                        LocalTime.of(20, 0)
                ),

                new Attraction(
                        4, 1, museum,
                        "Gallery",
                        BigDecimal.valueOf(3000),
                        90,
                        LocalTime.of(10, 0),
                        LocalTime.of(16, 0)
                ),

                new Attraction(
                        5, 1, history,
                        "Historic district",
                        BigDecimal.ZERO,
                        120,
                        LocalTime.of(8, 0),
                        LocalTime.of(20, 0)
                )
        );

        accommodations = List.of(

                new Accommodation(
                        1, 1,
                        "Budget Hotel",
                        BigDecimal.valueOf(20000),
                        2
                ),

                new Accommodation(
                        2, 1,
                        "Comfort Hotel",
                        BigDecimal.valueOf(40000),
                        4
                )
        );

        transports = List.of(

                new TransportOption(
                        1, 1,
                        "Bus",
                        "BUS",
                        BigDecimal.valueOf(10000),
                        360
                ),

                new TransportOption(
                        2, 1,
                        "Train",
                        "TRAIN",
                        BigDecimal.valueOf(18000),
                        180
                )
        );

        preferences = List.of(

                new Preference(
                        0, 1, museum, 0.9
                ),

                new Preference(
                        0, 1, history, 0.8
                ),

                new Preference(
                        0, 1, nature, 0.5
                )
        );
    }

    private OptimizationResult generate(
            TravelConstraint... constraints
    ) {

        PlanningData data =
                new PlanningData(
                        trip,
                        attractions,
                        accommodations,
                        transports,
                        preferences,
                        List.of(constraints)
                );

        return optimizationService.optimize(data);
    }

    private TravelConstraint constraint(
            ConstraintType type,
            String value
    ) {

        return new TravelConstraint(
                0,
                trip.getId(),
                type.name(),
                value
        );
    }

    private Set<Long> getVisitedAttractions(
            TravelPlan plan
    ) {

        return plan.getDays().stream()

                .flatMap(day ->
                        day.getItems().stream())

                .filter(ItineraryItem::isAttraction)

                .map(item ->
                        item.attraction().id())

                .collect(Collectors.toSet());
    }

    @Test
    void threeProfilesShouldBeGenerated() {

        OptimizationResult result = generate();

        assertTrue(result.hasAllProfiles());

        assertEquals(3, result.plans().size());
    }

    @Test
    void everyProfileShouldBePresent() {

        Set<ProfileType> profiles =
                generate().plans().stream()

                        .map(TravelPlan::getProfileType)

                        .collect(Collectors.toSet());

        assertEquals(
                Set.of(ProfileType.values()),
                profiles
        );
    }

    @Test
    void generatedPlansShouldBeValid() {

        OptimizationResult result = generate();

        assertTrue(result.hasAllProfiles());

        for (TravelPlan plan : result.plans()) {

            assertTrue(plan.isValid());

            assertTrue(
                    validationService.validatePlan(
                            plan,
                            List.of()
                    ).isValid()
            );
        }
    }

    @Test
    void generatedPlansShouldRespectBudget() {

        OptimizationResult result = generate();

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            assertTrue(
                    plan.getTotalCost().compareTo(
                            trip.getBudget()
                    ) <= 0
            );
        }
    }

    @Test
    void scoresShouldBeWithinRange() {

        OptimizationResult result = generate();

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            assertTrue(plan.getScore() >= 0);
            assertTrue(plan.getScore() <= 1);
        }
    }

    @Test
    void everyTripDayShouldBePresent() {

        OptimizationResult result = generate();

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            assertEquals(
                    trip.getDurationDays(),
                    plan.getDays().size()
            );
        }
    }

    @Test
    void requiredAttractionShouldBeIncluded() {

        OptimizationResult result =
                generate(
                        constraint(
                                ConstraintType.MUST_VISIT_ATTRACTION,
                                "2"
                        )
                );

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            assertTrue(
                    getVisitedAttractions(plan)
                            .contains(2L)
            );
        }
    }

    @Test
    void excludedAttractionShouldNotBeIncluded() {

        OptimizationResult result =
                generate(
                        constraint(
                                ConstraintType.EXCLUDE_ATTRACTION,
                                "1"
                        )
                );

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            assertFalse(
                    getVisitedAttractions(plan)
                            .contains(1L)
            );
        }
    }

    @Test
    void impossibleBudgetShouldReturnNoPlans() {

        trip.setBudget(
                BigDecimal.valueOf(1000)
        );

        OptimizationResult result = generate();

        assertFalse(result.hasValidPlans());

        assertFalse(result.messages().isEmpty());
    }

    @Test
    void unavailableRequiredAttractionShouldFail() {

        OptimizationResult result =
                generate(
                        constraint(
                                ConstraintType.MUST_VISIT_ATTRACTION,
                                "99999"
                        )
                );

        assertFalse(result.hasValidPlans());
    }

    @Test
    void contradictoryConstraintsShouldFail() {

        OptimizationResult result =
                generate(
                        constraint(
                                ConstraintType.MUST_VISIT_ATTRACTION,
                                "1"
                        ),

                        constraint(
                                ConstraintType.EXCLUDE_ATTRACTION,
                                "1"
                        )
                );

        assertFalse(result.hasValidPlans());
    }

    @Test
    void insufficientAccommodationShouldFail() {

        trip.setTravelerCount(5);

        OptimizationResult result = generate();

        assertFalse(result.hasValidPlans());
    }

    @Test
    void transportLimitShouldBeRespected() {

        OptimizationResult result =
                generate(
                        constraint(
                                ConstraintType.MAX_TRANSPORT_MINUTES,
                                "200"
                        )
                );

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            assertTrue(
                    plan.getTransportOptions().stream()

                            .mapToLong(
                                    TransportOption::durationMinutes
                            )

                            .sum() <= 200
            );
        }
    }

    @Test
    void dailyTimeLimitShouldBeRespected() {

        OptimizationResult result =
                generate(
                        constraint(
                                ConstraintType.MAX_DAILY_MINUTES,
                                "180"
                        )
                );

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            for (ItineraryDay day :
                    plan.getDays()) {

                assertTrue(
                        validationService
                                .calculateDailyMinutes(day)
                                <= 180
                );
            }
        }
    }

    @Test
    void attractionsShouldNotBeDuplicated() {

        OptimizationResult result = generate();

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            assertEquals(
                    plan.getAttractionCount(),
                    getVisitedAttractions(plan).size()
            );
        }
    }

    @Test
    void rankingShouldSortByScore() {

        List<TravelPlan> plans =
                optimizationService.rankPlans(
                        generate().plans()
                );

        assertEquals(3, plans.size());

        for (int i = 1;
             i < plans.size();
             i++) {

            assertTrue(
                    plans.get(i - 1).getScore()
                            >= plans.get(i).getScore()
            );
        }
    }

    @Test
    void openingHoursShouldBeRespected() {

        OptimizationResult result = generate();

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            for (ItineraryDay day :
                    plan.getDays()) {

                for (ItineraryItem item :
                        day.getItems()) {

                    assertTrue(
                            validationService
                                    .validateOpeningHours(item)
                    );
                }
            }
        }
    }

    @Test
    void itineraryItemsShouldNotOverlap() {

        OptimizationResult result = generate();

        assertTrue(result.hasValidPlans());

        for (TravelPlan plan : result.plans()) {

            for (ItineraryDay day :
                    plan.getDays()) {

                assertFalse(day.hasOverlaps());
            }
        }
    }

    @Test
    void optimizationShouldBeDeterministic() {

        OptimizationResult first = generate();

        OptimizationResult second = generate();

        assertTrue(first.hasAllProfiles());
        assertTrue(second.hasAllProfiles());

        for (int i = 0; i < 3; i++) {

            assertEquals(
                    first.plans().get(i).getTotalCost(),
                    second.plans().get(i).getTotalCost()
            );

            assertEquals(
                    first.plans().get(i).getScore(),
                    second.plans().get(i).getScore(),
                    0.000001
            );

            assertEquals(
                    getVisitedAttractions(
                            first.plans().get(i)
                    ),

                    getVisitedAttractions(
                            second.plans().get(i)
                    )
            );
        }
    }

    @Test
    void unsupportedTripDurationShouldFail() {

        trip.setEndDate(
                trip.getStartDate().plusDays(40)
        );

        assertFalse(
                generate().hasValidPlans()
        );
    }
}
