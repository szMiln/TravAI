
package hu.travai.ai;

import hu.travai.model.AttractionCategory;
import hu.travai.model.Preference;
import hu.travai.service.AIService;

import java.util.List;

public class OllamaManualTest {

    public static void main(String[] args)
            throws Exception {

        OllamaClient client =
                new OllamaClient();

        AIService aiService =
                new AIService(client);

        System.out.println(
                "Model: " + aiService.getModelName()
        );

        if (!aiService.isAvailable()) {

            System.out.println(
                    "Ollama or the required model is unavailable."
            );

            return;
        }

        System.out.println(
                "AI connection successful."
        );

        List<AttractionCategory> categories =
                List.of(

                        new AttractionCategory(1, "Culture"),
                        new AttractionCategory(2, "History"),
                        new AttractionCategory(3, "Nature"),
                        new AttractionCategory(4, "Museum"),
                        new AttractionCategory(5, "Entertainment"),
                        new AttractionCategory(6, "Gastronomy"),
                        new AttractionCategory(7, "Architecture"),
                        new AttractionCategory(8, "Relaxation")
                );

        String input = """
                Szeretem a történelmi épületeket,
                múzeumokat és a helyi gasztronómiát.
                Nem szeretem az éjszakai szórakozóhelyeket.
                """;

        System.out.println(
                "\nUser input:\n" + input
        );

        List<Preference> preferences =
                aiService.interpretPreferences(
                        1,
                        input,
                        categories
                );

        System.out.println(
                "\nAI-generated preferences:\n"
        );

        for (Preference preference : preferences) {

            System.out.printf(
                    "%-16s : %.2f%n",
                    preference.category().name(),
                    preference.weight()
            );
        }

        System.out.println(
                "\nAI test completed."
        );
    }
}
