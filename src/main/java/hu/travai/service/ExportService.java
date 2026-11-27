
package hu.travai.service;

import hu.travai.model.*;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.io.BufferedWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.Locale;

public class ExportService {

    private final BudgetService budgetService =
            new BudgetService();

    // ========================================
    // PDF EXPORT
    // ========================================

    public void exportToPDF(
            TravelPlan plan,
            Path outputPath
    ) throws IOException {

        try (PDDocument document = new PDDocument()) {

            document.getDocumentInformation()
                    .setTitle(
                            "TravAI - "
                                    + plan.getTrip().getName()
                    );

            document.getDocumentInformation()
                    .setAuthor("TravAI");

            document.getDocumentInformation()
                    .setCreator("TravAI 1.0");

            PDType0Font font;

            try (InputStream fontStream =
                         ExportService.class.getResourceAsStream(
                                 "/org/apache/pdfbox/resources/ttf/"
                                         + "LiberationSans-Regular.ttf"
                         )) {

                if (fontStream == null) {

                    throw new IOException(
                            "PDF font resource not found."
                    );
                }

                font = PDType0Font.load(
                        document,
                        fontStream
                );
            }

            try (PdfWriter writer =
                         new PdfWriter(document, font)) {

                Trip trip = plan.getTrip();

                writer.heading(trip.getName(), 23);

                writer.line(
                        trip.getDestination().toString(),
                        13
                );

                writer.line(
                        "Travel profile: "
                                + plan.getProfileType().name()
                );

                writer.line(
                        "Travel dates: "
                                + trip.getStartDate()
                                + " - "
                                + trip.getEndDate()
                );

                writer.line(
                        "Travelers: "
                                + trip.getTravelerCount()
                                + " | Days: "
                                + trip.getDurationDays()
                );

                writer.line(
                        "Plan status: "
                                + (plan.isValid()
                                ? "Valid"
                                : "Requires revalidation")
                );

                writer.line(
                        String.format(
                                Locale.ENGLISH,
                                "Optimization score: %.3f",
                                plan.getScore()
                        )
                );

                // Budget summary

                writer.section("Budget summary");

                writer.line(
                        "Travel budget: "
                                + money(trip.getBudget())
                );

                writer.line(
                        "Estimated total cost: "
                                + money(
                                budgetService
                                        .calculateTotalCost(plan)
                        )
                );

                writer.line(
                        "Remaining budget: "
                                + money(
                                budgetService
                                        .calculateRemainingBudget(plan)
                        )
                );

                writer.line(
                        "Budget utilization: "
                                + budgetService
                                .calculateBudgetUsage(plan)
                                .toPlainString()
                                + "%"
                );

                // Accommodation

                writer.section("Accommodation");

                if (plan.getAccommodation() == null) {

                    writer.line("No accommodation selected.");

                } else {

                    writer.line(
                            plan.getAccommodation().name()
                    );

                    writer.line(
                            "Number of nights: "
                                    + trip.getNumberOfNights()
                    );

                    writer.line(
                            "Accommodation cost: "
                                    + money(
                                    budgetService
                                            .calculateAccommodationCost(plan)
                            )
                    );
                }

                // Transport

                writer.section("Transport");

                if (plan.getTransportOptions().isEmpty()) {

                    writer.line(
                            "No transport option selected."
                    );
                }

                for (TransportOption option :
                        plan.getTransportOptions()) {

                    writer.line(
                            option.name()
                                    + " | "
                                    + option.durationMinutes()
                                    + " min"
                    );

                    writer.line(
                            "Cost: "
                                    + money(
                                    option.calculateCost(
                                            trip.getTravelerCount()
                                    )
                            )
                    );
                }

                // Daily itinerary

                writer.section("Daily itinerary");

                int dayNumber = 1;

                for (ItineraryDay day : plan.getDays()) {

                    writer.heading(
                            "Day " + dayNumber++
                                    + " - " + day.getDate(),
                            14
                    );

                    if (day.getItems().isEmpty()) {

                        writer.line(
                                "Free time / No scheduled activities"
                        );
                    }

                    for (ItineraryItem item :
                            day.getItems()) {

                        writer.line(
                                item.startTime()
                                        + " - "
                                        + item.endTime()
                                        + " | "
                                        + item.name()
                                        + " | "
                                        + money(item.cost())
                        );
                    }

                    writer.line(
                            "Daily activity cost: "
                                    + money(day.getTotalCost())
                    );

                    writer.space(12);
                }

                // Additional expenses

                writer.section("Additional expenses");

                if (plan.getExpenses().isEmpty()) {

                    writer.line(
                            "No additional expenses recorded."
                    );
                }

                BigDecimal projectedTotal =
                        budgetService.calculateTotalCost(plan);

                for (Expense expense :
                        plan.getExpenses()) {

                    writer.line(
                            expense.category().name()
                                    + " - "
                                    + expense.description()
                    );

                    writer.line(
                            "Estimated: "
                                    + money(expense.estimatedAmount())
                                    + " | Actual: "
                                    + (expense.actualAmount() == null
                                    ? "Not recorded"
                                    : money(expense.actualAmount()))
                    );

                    projectedTotal = projectedTotal
                            .subtract(expense.estimatedAmount())
                            .add(expense.getEffectiveAmount());
                }

                writer.space(8);

                writer.line(
                        "Estimated additional expenses: "
                                + money(
                                budgetService
                                        .calculateAdditionalExpenses(plan)
                        )
                );

                writer.line(
                        "Recorded actual additional expenses: "
                                + money(
                                budgetService
                                        .calculateTrackedActualExpenses(plan)
                        )
                );

                writer.line(
                        "Projected total: "
                                + money(projectedTotal)
                );

                writer.section("Important information");

                writer.line(
                        "All prices are estimates based on "
                                + "demonstration catalog data."
                );

                writer.line(
                        "No travel bookings have been confirmed."
                );

                writer.line(
                        "Opening hours, prices and availability "
                                + "should be verified before traveling."
                );

                writer.line(
                        "Meals and other additional expenses "
                                + "may not be fully included."
                );
            }

            document.save(outputPath.toFile());
        }
    }

    // ========================================
    // CSV EXPORT
    // ========================================

    public void exportToCSV(
            TravelPlan plan,
            Path outputPath
    ) throws IOException {

        CSVFormat format = CSVFormat.EXCEL.builder()

                .setDelimiter(',')

                .setHeader(
                        "Record type",
                        "Date",
                        "Start time",
                        "End time",
                        "Name",
                        "Category",
                        "Estimated HUF",
                        "Actual HUF",
                        "Details"
                )

                .get();

        try (BufferedWriter writer =
                     Files.newBufferedWriter(
                             outputPath,
                             StandardCharsets.UTF_8
                     )) {

            // UTF-8 BOM for Excel

            // UTF-8 BOM for Excel

            writer.write('\uFEFF');

            try (CSVPrinter csv =
                         new CSVPrinter(writer, format)) {

                Trip trip = plan.getTrip();

                csv.printRecord(
                        "TRIP", "", "", "",
                        safeCsv(trip.getName()),
                        "",
                        "", "",
                        safeCsv(trip.getDestination().toString())
                );

                csv.printRecord(
                        "PROFILE", "", "", "",
                        plan.getProfileType().name(),
                        "", "", "",
                        plan.isValid()
                                ? "Valid"
                                : "Requires revalidation"
                );

                csv.printRecord(
                        "BUDGET", "", "", "",
                        "Travel budget", "",
                        trip.getBudget().toPlainString(),
                        "", ""
                );

                csv.printRecord(
                        "TOTAL", "", "", "",
                        "Estimated total cost", "",
                        budgetService.calculateTotalCost(plan)
                                .toPlainString(),
                        "", ""
                );

                csv.printRecord(
                        "REMAINING", "", "", "",
                        "Remaining budget", "",
                        budgetService
                                .calculateRemainingBudget(plan)
                                .toPlainString(),
                        "", ""
                );

                if (plan.getAccommodation() != null) {

                    csv.printRecord(
                            "ACCOMMODATION",
                            trip.getStartDate(),
                            "", "",
                            safeCsv(plan.getAccommodation().name()),
                            "Accommodation",
                            budgetService
                                    .calculateAccommodationCost(plan)
                                    .toPlainString(),
                            "",
                            trip.getNumberOfNights() + " nights"
                    );
                }

                for (TransportOption option :
                        plan.getTransportOptions()) {

                    csv.printRecord(
                            "TRANSPORT", "", "", "",
                            safeCsv(option.name()),
                            "Transport",
                            option.calculateCost(
                                    trip.getTravelerCount()
                            ).toPlainString(),
                            "",
                            option.durationMinutes() + " min"
                    );
                }

                for (ItineraryDay day : plan.getDays()) {

                    if (day.getItems().isEmpty()) {

                        csv.printRecord(
                                "FREE_TIME",
                                day.getDate(),
                                "", "",
                                "Free time",
                                "", "0", "", ""
                        );
                    }

                    for (ItineraryItem item :
                            day.getItems()) {

                        csv.printRecord(
                                "ACTIVITY",
                                day.getDate(),
                                item.startTime(),
                                item.endTime(),
                                safeCsv(item.name()),
                                item.attraction() == null
                                        ? ""
                                        : safeCsv(
                                        item.attraction()
                                                .category().name()
                                ),
                                item.cost().toPlainString(),
                                "",
                                item.getDurationMinutes()
                                        + " min"
                        );
                    }
                }

                for (Expense expense :
                        plan.getExpenses()) {

                    csv.printRecord(
                            "EXPENSE", "", "", "",
                            safeCsv(expense.description()),
                            safeCsv(expense.category().name()),
                            expense.estimatedAmount()
                                    .toPlainString(),
                            expense.actualAmount() == null
                                    ? ""
                                    : expense.actualAmount()
                                    .toPlainString(),
                            ""
                    );
                }

                csv.flush();
            }
        }
    }

    // ========================================
    // HELPERS
    // ========================================

    private String money(BigDecimal amount) {

        return NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("hu-HU")
        ).format(amount) + " HUF";
    }

    private String safeCsv(String text) {

        if (text == null) {
            return "";
        }

        String trimmed = text.stripLeading();

        // Prevent spreadsheet formula injection.

        if (trimmed.startsWith("=")
                || trimmed.startsWith("+")
                || trimmed.startsWith("-")
                || trimmed.startsWith("@")
                || text.startsWith("\t")
                || text.startsWith("\r")
                || text.startsWith("\n")) {

            return "'" + text;
        }

        return text;
    }

    // ========================================
    // PDF PAGE WRITER
    // ========================================

    private static class PdfWriter
            implements AutoCloseable {

        private static final float MARGIN = 45;

        private static final float PAGE_WIDTH =
                PDRectangle.A4.getWidth();

        private static final float PAGE_HEIGHT =
                PDRectangle.A4.getHeight();

        private static final Color BLUE =
                new Color(37, 99, 235);

        private static final Color DARK =
                new Color(15, 23, 42);

        private static final Color GRAY =
                new Color(100, 116, 139);

        private final PDDocument document;
        private final PDType0Font font;

        private PDPageContentStream stream;

        private float y;

        private int pageNumber = 0;

        PdfWriter(
                PDDocument document,
                PDType0Font font
        ) throws IOException {

            this.document = document;
            this.font = font;

            newPage();
        }

        private void newPage() throws IOException {

            if (stream != null) {

                writeFooter();
                stream.close();
            }

            PDPage page =
                    new PDPage(PDRectangle.A4);

            document.addPage(page);

            stream = new PDPageContentStream(
                    document,
                    page
            );

            pageNumber++;

            stream.setNonStrokingColor(BLUE);

            stream.addRect(
                    0,
                    PAGE_HEIGHT - 8,
                    PAGE_WIDTH,
                    8
            );

            stream.fill();

            writeText(
                    "TravAI",
                    MARGIN,
                    PAGE_HEIGHT - 45,
                    22,
                    BLUE
            );

            writeText(
                    "TRAVEL ITINERARY",
                    MARGIN,
                    PAGE_HEIGHT - 62,
                    10,
                    GRAY
            );

            y = PAGE_HEIGHT - 95;
        }

        void section(String text)
                throws IOException {

            ensureSpace(65);

            y -= 10;

            heading(text, 17);

            stream.setStrokingColor(
                    new Color(203, 213, 225)
            );

            stream.moveTo(MARGIN, y);

            stream.lineTo(
                    PAGE_WIDTH - MARGIN,
                    y
            );

            stream.stroke();

            y -= 13;
        }

        void heading(
                String text,
                float size
        ) throws IOException {

            wrappedText(
                    text,
                    size,
                    BLUE,
                    size + 8
            );
        }

        void line(String text)
                throws IOException {

            line(text, 11);
        }

        void line(
                String text,
                float size
        ) throws IOException {

            wrappedText(
                    text,
                    size,
                    DARK,
                    size + 6
            );
        }

        void space(float amount)
                throws IOException {

            ensureSpace(amount);

            y -= amount;
        }

        private void wrappedText(
                String text,
                float size,
                Color color,
                float lineHeight
        ) throws IOException {

            text = sanitize(text);

            float maxWidth =
                    PAGE_WIDTH - MARGIN * 2;

            StringBuilder line =
                    new StringBuilder();

            for (String word : text.split("\\s+")) {

                String candidate =
                        line.isEmpty()
                                ? word
                                : line + " " + word;

                if (textWidth(candidate, size)
                        <= maxWidth) {

                    line.setLength(0);
                    line.append(candidate);

                } else {

                    if (!line.isEmpty()) {

                        writeLine(
                                line.toString(),
                                size,
                                color,
                                lineHeight
                        );

                        line.setLength(0);
                    }

                    // Split exceptionally long words.

                    for (int i = 0; i < word.length();) {

                        int codePoint =
                                word.codePointAt(i);

                        String character =
                                new String(
                                        Character.toChars(codePoint)
                                );

                        if (!line.isEmpty()
                                && textWidth(
                                line.toString() + character,
                                size
                        ) > maxWidth) {

                            writeLine(
                                    line.toString(),
                                    size,
                                    color,
                                    lineHeight
                            );

                            line.setLength(0);
                        }

                        line.append(character);

                        i += Character.charCount(codePoint);
                    }
                }
            }

            if (!line.isEmpty()) {

                writeLine(
                        line.toString(),
                        size,
                        color,
                        lineHeight
                );
            }
        }

        private float textWidth(
                String text,
                float size
        ) throws IOException {

            return font.getStringWidth(text)
                    / 1000f * size;
        }

        private String sanitize(String text)
                throws IOException {

            if (text == null) {
                return "";
            }

            StringBuilder result =
                    new StringBuilder();

            for (int i = 0; i < text.length();) {

                int codePoint = text.codePointAt(i);

                String character = new String(
                        Character.toChars(codePoint)
                );

                if (Character.isWhitespace(codePoint)
                        || Character.isSpaceChar(codePoint)) {

                    result.append(' ');

                } else {

                    try {

                        font.encode(character);

                        result.append(character);

                    } catch (IllegalArgumentException e) {

                        result.append('?');
                    }
                }

                i += Character.charCount(codePoint);
            }

            return result.toString();
        }

        private void writeLine(
                String text,
                float size,
                Color color,
                float lineHeight
        ) throws IOException {

            ensureSpace(lineHeight);

            writeText(
                    text,
                    MARGIN,
                    y,
                    size,
                    color
            );

            y -= lineHeight;
        }

        private void writeText(
                String text,
                float x,
                float y,
                float size,
                Color color
        ) throws IOException {

            stream.beginText();

            stream.setFont(font, size);

            stream.setNonStrokingColor(color);

            stream.newLineAtOffset(x, y);

            stream.showText(text);

            stream.endText();
        }

        private void ensureSpace(
                float requiredHeight
        ) throws IOException {

            if (y - requiredHeight < 65) {

                newPage();
            }
        }

        private void writeFooter()
                throws IOException {

            writeText(
                    "Generated by TravAI 1.0",
                    MARGIN,
                    30,
                    9,
                    GRAY
            );

            writeText(
                    "Page " + pageNumber,
                    PAGE_WIDTH - 90,
                    30,
                    9,
                    GRAY
            );
        }

        @Override
        public void close() throws IOException {

            if (stream != null) {

                try {

                    writeFooter();

                } finally {

                    stream.close();
                    stream = null;
                }
            }
        }
    }
}
