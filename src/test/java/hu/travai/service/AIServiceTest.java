
package hu.travai.service;

import hu.travai.ai.AIProvider;
import hu.travai.model.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AIServiceTest {

    private AIService aiService;

    private List<AttractionCategory> categories;

    @BeforeEach
    void setUp() {

        AIProvider mockProvider = new AIProvider() {

            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public String generate(
                    String prompt,
                    boolean jsonMode
            ) {

                return """
                        {
                            "preferences": {
                                "Culture": 0.8,
                                "History": 0.9,
                                "Nature": 0.3
                            }
                        }
                        """;
            }

            @Override
            public String getModelName() {
                return "test-model";
            }
        };

        aiService = new AIService(mockProvider);

        categories = List.of(

                new AttractionCategory(
                        1, "Culture"
                ),

                new AttractionCategory(
                        2, "History"
                ),

                new AttractionCategory(
                        3, "Nature"
                )
        );
    }

    @Test
    void aiShouldBeAvailable() {

        assertTrue(aiService.isAvailable());
    }

    @Test
    void modelNameShouldBeAvailable() {

        assertEquals(
                "test-model",
                aiService.getModelName()
        );
    }

    @Test
    void preferencesShouldBeInterpreted()
            throws Exception {

        List<Preference> preferences =
                aiService.interpretPreferences(
                        1,
                        "I like history and culture.",
                        categories
                );

        assertEquals(
                3,
                preferences.size()
        );

        assertEquals(
                0.9,
                preferences.get(1).weight(),
                0.000001
        );
    }

    @Test
    void missingCategoryShouldBeNeutral()
            throws Exception {

        String json = """
                {
                    "preferences": {
                        "Culture": 0.8
                    }
                }
                """;

        List<Preference> preferences =
                aiService.parsePreferences(
                        1,
                        json,
                        categories
                );

        assertEquals(
                0.5,
                preferences.get(1).weight(),
                0.000001
        );
    }

    @Test
    void excessiveWeightsShouldBeClamped()
            throws Exception {

        String json = """
                {
                    "preferences": {
                        "Culture": 5.0,
                        "History": -2.0
                    }
                }
                """;

        List<Preference> preferences =
                aiService.parsePreferences(
                        1,
                        json,
                        categories
                );

        assertEquals(
                1.0,
                preferences.get(0).weight()
        );

        assertEquals(
                0.0,
                preferences.get(1).weight()
        );
    }

    @Test
    void unknownCategoriesShouldBeIgnored()
            throws Exception {

        String json = """
                {
                    "preferences": {
                        "Culture": 0.8,
                        "Unknown": 1.0
                    }
                }
                """;

        List<Preference> preferences =
                aiService.parsePreferences(
                        1,
                        json,
                        categories
                );

        assertEquals(
                3,
                preferences.size()
        );

        assertFalse(
                preferences.stream()
                        .anyMatch(preference ->
                                preference.category()
                                        .name()
                                        .equals("Unknown"))
        );
    }

    @Test
    void invalidJsonShouldBeRejected() {

        assertThrows(
                IOException.class,

                () -> aiService.parsePreferences(
                        1,
                        "Invalid JSON",
                        categories
                )
        );
    }

    @Test
    void invalidStructureShouldBeRejected() {

        assertThrows(
                IOException.class,

                () -> aiService.parsePreferences(
                        1,
                        "{\"weights\": {}}",
                        categories
                )
        );
    }

    @Test
    void emptyInputShouldBeRejected() {

        assertThrows(
                IllegalArgumentException.class,

                () -> aiService.interpretPreferences(
                        1,
                        "",
                        categories
                )
        );
    }

    @Test
    void preferencesShouldBelongToTrip()
            throws Exception {

        List<Preference> preferences =
                aiService.interpretPreferences(
                        42,
                        "I like museums.",
                        categories
                );

        assertTrue(
                preferences.stream()
                        .allMatch(preference ->
                                preference.tripId() == 42)
        );
    }

    @Test
    void nonNumericWeightsShouldBeNeutral()
            throws Exception {

        String json = """
                {
                    "preferences": {
                        "Culture": "high"
                    }
                }
                """;

        List<Preference> preferences =
                aiService.parsePreferences(
                        1,
                        json,
                        categories
                );

        assertEquals(
                0.5,
                preferences.getFirst().weight()
        );
    }

    @Test
    void excessiveInputLengthShouldBeRejected() {

        assertThrows(
                IllegalArgumentException.class,

                () -> aiService.interpretPreferences(
                        1,
                        "a".repeat(2001),
                        categories
                )
        );
    }
}
