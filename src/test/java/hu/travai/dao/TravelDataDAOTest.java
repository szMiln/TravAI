
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TravelDataDAOTest {

    @TempDir
    Path tempDir;

    private TravelDataDAO travelDataDAO;
    private DestinationDAO destinationDAO;

    @BeforeEach
    void setUp() throws Exception {

        DatabaseManager databaseManager =
                new DatabaseManager(
                        tempDir.resolve("test.db")
                );

        databaseManager.initializeDatabase();

        travelDataDAO =
                new TravelDataDAO(databaseManager);

        destinationDAO =
                new DestinationDAO(databaseManager);
    }

    @Test
    void categoriesShouldBeAvailable()
            throws Exception {

        assertEquals(
                8,
                travelDataDAO.findCategories().size()
        );
    }

    @Test
    void attractionsShouldBeAvailable()
            throws Exception {

        int total = 0;

        for (Destination destination :
                destinationDAO.findAll()) {

            List<Attraction> attractions =
                    travelDataDAO.findAttractions(
                            destination.getId()
                    );

            assertFalse(attractions.isEmpty());

            total += attractions.size();
        }

        assertEquals(24, total);
    }

    @Test
    void accommodationsShouldBeAvailable()
            throws Exception {

        int total = 0;

        for (Destination destination :
                destinationDAO.findAll()) {

            total += travelDataDAO.findAccommodations(
                    destination.getId()
            ).size();
        }

        assertEquals(9, total);
    }

    @Test
    void transportOptionsShouldBeAvailable()
            throws Exception {

        int total = 0;

        for (Destination destination :
                destinationDAO.findAll()) {

            total += travelDataDAO.findTransportOptions(
                    destination.getId()
            ).size();
        }

        assertEquals(9, total);
    }

    @Test
    void attractionsShouldBelongToDestination()
            throws Exception {

        for (Destination destination :
                destinationDAO.findAll()) {

            List<Attraction> attractions =
                    travelDataDAO.findAttractions(
                            destination.getId()
                    );

            for (Attraction attraction : attractions) {

                assertEquals(
                        destination.getId(),
                        attraction.destinationId()
                );
            }
        }
    }

    @Test
    void attractionCostShouldBeCalculatedCorrectly() {

        Attraction attraction = sampleAttraction();

        assertEquals(
                BigDecimal.valueOf(15000),
                attraction.calculateCost(3)
        );
    }

    @Test
    void openingHoursShouldBeValidated() {

        Attraction attraction = sampleAttraction();

        assertTrue(
                attraction.isAvailableAt(
                        LocalTime.of(10, 0)
                )
        );

        assertTrue(
                attraction.isAvailableAt(
                        LocalTime.of(15, 30)
                )
        );

        assertFalse(
                attraction.isAvailableAt(
                        LocalTime.of(8, 0)
                )
        );

        assertFalse(
                attraction.isAvailableAt(
                        LocalTime.of(16, 0)
                )
        );
    }

    @Test
    void accommodationCapacityShouldBeValidated() {

        Accommodation accommodation =
                new Accommodation(
                        1,
                        1,
                        "Test Hotel",
                        BigDecimal.valueOf(30000),
                        2
                );

        assertTrue(
                accommodation.canAccommodate(2)
        );

        assertFalse(
                accommodation.canAccommodate(3)
        );
    }

    @Test
    void accommodationCostShouldBeCalculated() {

        Accommodation accommodation =
                new Accommodation(
                        1,
                        1,
                        "Test Hotel",
                        BigDecimal.valueOf(30000),
                        2
                );

        assertEquals(
                BigDecimal.valueOf(90000),
                accommodation.calculateCost(3)
        );
    }

    @Test
    void transportCostShouldBeCalculated() {

        TransportOption transport =
                new TransportOption(
                        1,
                        1,
                        "Test Train",
                        "TRAIN",
                        BigDecimal.valueOf(15000),
                        180
                );

        assertEquals(
                BigDecimal.valueOf(30000),
                transport.calculateCost(2)
        );
    }

    @Test
    void invalidPreferenceWeightShouldFail() {

        AttractionCategory category =
                new AttractionCategory(1, "Culture");

        assertThrows(
                IllegalArgumentException.class,
                () -> new Preference(
                        1, 1, category, 1.5
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Preference(
                        1, 1, category, -0.5
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Preference(
                        1, 1, category, Double.NaN
                )
        );
    }

    @Test
    void profileWeightsShouldSumToOne() {

        for (ProfileType profile :
                ProfileType.values()) {

            double total =
                    profile.getCostWeight()
                            + profile.getPreferenceWeight()
                            + profile.getTimeWeight()
                            + profile.getComfortWeight();

            assertEquals(1.0, total, 0.000001);
        }
    }

    private Attraction sampleAttraction() {

        return new Attraction(
                1,
                1,
                new AttractionCategory(1, "Museum"),
                "Test Museum",
                BigDecimal.valueOf(5000),
                90,
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );
    }
}
