
package hu.travai.service;

import hu.travai.model.*;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class ExportServiceTest {

    @TempDir
    Path tempDir;

    private ExportService exportService;

    private TravelPlan plan;

    @BeforeEach
    void setUp() {

        exportService = new ExportService();

        Trip trip = new Trip(
                1,
                1,
                new Destination(
                        1,
                        "Vienna",
                        "Austria"
                ),
                "Bécsi kirándulás",
                LocalDate.of(2027, 5, 10),
                LocalDate.of(2027, 5, 10),
                2,
                BigDecimal.valueOf(200000)
        );

        plan = new TravelPlan(
                1,
                trip,
                ProfileType.BALANCED
        );

        ItineraryDay day = new ItineraryDay(
                1,
                trip.getStartDate(),
                480
        );

        day.addItem(
                new ItineraryItem(
                        1,
                        null,
                        "Museum visit",
                        LocalTime.of(9, 0),
                        LocalTime.of(11, 0),
                        BigDecimal.valueOf(10000)
                )
        );

        plan.addDay(day);

        plan.addExpense(
                new Expense(
                        1,
                        1,
                        new ExpenseCategory(1, "Food"),
                        "Vacsora",
                        BigDecimal.valueOf(8000),
                        BigDecimal.valueOf(9000)
                )
        );

        new BudgetService().updateTotalCost(plan);

        plan.setScore(0.65);

        plan.setValid(true);
    }

    @Test
    void pdfShouldBeCreated() throws Exception {

        Path file = tempDir.resolve("plan.pdf");

        exportService.exportToPDF(plan, file);

        assertTrue(Files.exists(file));

        assertTrue(Files.size(file) > 0);

        try (PDDocument document =
                     Loader.loadPDF(file.toFile())) {

            assertTrue(
                    document.getNumberOfPages() > 0
            );
        }
    }

    @Test
    void pdfShouldContainTravelData()
            throws Exception {

        Path file = tempDir.resolve("plan.pdf");

        exportService.exportToPDF(plan, file);

        try (PDDocument document =
                     Loader.loadPDF(file.toFile())) {

            String text =
                    new PDFTextStripper()
                            .getText(document);

            assertTrue(text.contains("TravAI"));

            assertTrue(text.contains("Bécsi kirándulás"));

            assertTrue(text.contains("Museum visit"));

            assertTrue(text.contains("Vacsora"));
        }
    }

    @Test
    void csvShouldBeCreated()
            throws Exception {

        Path file = tempDir.resolve("plan.csv");

        exportService.exportToCSV(plan, file);

        assertTrue(Files.exists(file));

        assertTrue(Files.size(file) > 0);

        String content = Files.readString(file);

        assertTrue(content.startsWith("\uFEFF"));
        assertTrue(content.contains("Record type,Date"));
    }

    @Test
    void csvShouldContainTravelData()
            throws Exception {

        Path file = tempDir.resolve("plan.csv");

        exportService.exportToCSV(plan, file);

        String content = Files.readString(file);

        assertTrue(content.contains("Bécsi kirándulás"));

        assertTrue(content.contains("Museum visit"));

        assertTrue(content.contains("Vacsora"));

        assertTrue(content.contains("8000,9000"));
    }
}
