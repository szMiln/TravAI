
package hu.travai.controller;

import hu.travai.model.*;
import hu.travai.service.TravelPlanService;
import hu.travai.util.DialogUtil;
import hu.travai.service.ExportService;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.FileChooser;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.io.File;
import java.io.IOException;

public class SavedPlansController {

    @FXML
    private VBox plansContainer;

    @FXML
    private Label planCountLabel;

    @FXML
    private Label statusLabel;

    private TravelPlanService travelPlanService;
    private final ExportService exportService =
            new ExportService();

    public void initializeModule(
            TravelPlanService travelPlanService
    ) {

        this.travelPlanService = travelPlanService;

        refreshPlans();
    }

    @FXML
    private void refreshPlans() {

        plansContainer.getChildren().clear();
        statusLabel.setText("");

        try {

            List<TravelPlan> plans =
                    travelPlanService.getAllPlans();

            planCountLabel.setText(
                    plans.size() + " saved plan(s)"
            );

            if (plans.isEmpty()) {

                VBox emptyCard = new VBox(12);

                emptyCard.setAlignment(Pos.CENTER);

                emptyCard.setMinHeight(180);

                emptyCard.getStyleClass()
                        .add("stat-card");

                Label title = new Label(
                        "No saved plans yet"
                );

                title.getStyleClass()
                        .add("section-title");

                Label description = new Label(
                        "Generate and save travel plans "
                                + "using the AI Planner."
                );

                description.getStyleClass()
                        .add("subtitle");

                description.setWrapText(true);

                emptyCard.getChildren().addAll(
                        title,
                        description
                );

                plansContainer.getChildren()
                        .add(emptyCard);

                return;
            }

            for (TravelPlan plan : plans) {

                plansContainer.getChildren()
                        .add(createPlanCard(plan));
            }

        } catch (SQLException e) {

            planCountLabel.setText("Unavailable");

            statusLabel.setText(
                    "Unable to load saved plans."
            );

            e.printStackTrace();
        }
    }

    private VBox createPlanCard(TravelPlan plan) {

        VBox card = new VBox(12);

        card.getStyleClass().addAll(
                "stat-card",
                "plan-card",
                "plan-" + plan.getProfileType()
                        .name()
                        .toLowerCase(Locale.ROOT)
        );

        Label title = new Label(
                plan.getTrip().getName()
        );

        title.getStyleClass()
                .add("section-title");

        title.setWrapText(true);

        Label profile = new Label(
                plan.getProfileType().name()
        );

        profile.getStyleClass()
                .add("role-label");

        Label cost = new Label(
                formatMoney(plan.getTotalCost())
        );

        cost.getStyleClass()
                .add("stat-value");

        Label validity = new Label(
                plan.isValid()
                        ? "Valid plan"
                        : "Requires revalidation"
        );

        validity.setStyle(
                plan.isValid()
                        ? "-fx-text-fill: #4ade80;"
                        : "-fx-text-fill: #fbbf24;"
        );

        Label destination = detail(
                plan.getTrip().getDestination()
                        .toString()
        );

        Label date = detail(
                plan.getTrip().getStartDate()
                        + " - "
                        + plan.getTrip().getEndDate()
        );

        Label travelers = detail(
                plan.getTrip().getTravelerCount()
                        + " traveler(s)"
        );

        Label score = detail(
                String.format(
                        Locale.ENGLISH,
                        "Profile score: %.3f",
                        plan.getScore()
                )
        );

        Label attractions = detail(
                "Attractions: "
                        + plan.getAttractionCount()
        );

        Button viewButton = new Button(
                "View itinerary"
        );

        viewButton.getStyleClass()
                .add("secondary-button");

        viewButton.setOnAction(
                event -> showPlanDetails(plan)
        );

        Button deleteButton = new Button(
                "Delete plan"
        );

        deleteButton.getStyleClass()
                .add("danger-button");

        deleteButton.setOnAction(
                event -> deletePlan(plan)
        );

        Button validateButton = new Button("Revalidate");

        validateButton.getStyleClass()
                .add("primary-button");

        validateButton.setOnAction(
                event -> revalidatePlan(plan)
        );

        Button editButton = new Button("Edit itinerary");

        editButton.getStyleClass()
                .add("secondary-button");

        editButton.setOnAction(
                event -> editItinerary(plan)
        );


        Button exportPdfButton = new Button("Export PDF");

        exportPdfButton.getStyleClass()
                .add("export-button");

        exportPdfButton.setOnAction(
                event -> exportPlan(plan, true)
        );

        Button exportCsvButton = new Button("Export CSV");

        exportCsvButton.getStyleClass()
                .add("export-button");

        exportCsvButton.setOnAction(
                event -> exportPlan(plan, false)
        );

        FlowPane actions = new FlowPane(12, 10);

        actions.getChildren().addAll(
                viewButton,
                editButton,
                validateButton,
                exportPdfButton,
                exportCsvButton,
                deleteButton
        );


        card.getChildren().addAll(
                title,
                profile,
                validity,
                cost,
                destination,
                date,
                travelers,
                score,
                attractions,
                new Separator(),
                actions
        );

        return card;
    }

    private void showPlanDetails(TravelPlan plan) {

        VBox content = new VBox(18);

        content.setPadding(new Insets(25));

        content.getStyleClass()
                .add("root-container");

        Label title = new Label(
                plan.getProfileType().name()
                        + " - "
                        + plan.getTrip().getName()
        );

        title.getStyleClass()
                .add("form-title");

        title.setWrapText(true);

        content.getChildren().addAll(
                title,

                detail(
                        "Saved plan ID: "
                                + plan.getId()
                ),

                detail(
                        "Destination: "
                                + plan.getTrip().getDestination()
                ),

                detail(
                        "Total estimated cost: "
                                + formatMoney(plan.getTotalCost())
                ),

                detail(
                        "Accommodation: "
                                + (
                                plan.getAccommodation() == null
                                        ? "None"
                                        : plan.getAccommodation().name()
                        )
                )
        );

        if (!plan.isValid()) {

            Label warning = detail(
                    "Travel settings have changed. "
                            + "This plan requires revalidation."
            );

            warning.setStyle(
                    "-fx-text-fill: #fbbf24;"
            );

            content.getChildren().add(warning);
        }

        for (TransportOption option :
                plan.getTransportOptions()) {

            content.getChildren().add(
                    detail(
                            "Transport: "
                                    + option.name()
                    )
            );
        }

        content.getChildren().add(
                new Separator()
        );

        int dayNumber = 1;

        for (ItineraryDay day : plan.getDays()) {

            VBox dayCard = new VBox(12);

            dayCard.getStyleClass()
                    .add("stat-card");

            Label dayTitle = new Label(
                    "Day " + dayNumber++
                            + " - "
                            + day.getDate()
            );

            dayTitle.getStyleClass()
                    .add("section-title");

            dayCard.getChildren().add(dayTitle);

            if (day.getItems().isEmpty()) {

                dayCard.getChildren().add(
                        detail("Free time")
                );
            }

            for (ItineraryItem item :
                    day.getItems()) {

                Label time = new Label(
                        item.startTime()
                                + " - "
                                + item.endTime()
                );

                time.getStyleClass()
                        .add("trip-budget");

                VBox itemBox = new VBox(
                        5,
                        time,
                        detail(item.name()),
                        detail(
                                formatMoney(item.cost())
                        )
                );

                dayCard.getChildren().add(
                        itemBox
                );
            }

            dayCard.getChildren().addAll(
                    new Separator(),

                    detail(
                            "Daily activity cost: "
                                    + formatMoney(
                                    day.getTotalCost()
                            )
                    )
            );

            content.getChildren().add(dayCard);
        }

        if (!plan.getExpenses().isEmpty()) {

            VBox expenseCard = new VBox(10);

            expenseCard.getStyleClass()
                    .add("stat-card");

            Label expenseTitle =
                    new Label("Additional expenses");

            expenseTitle.getStyleClass()
                    .add("section-title");

            expenseCard.getChildren()
                    .add(expenseTitle);

            for (Expense expense :
                    plan.getExpenses()) {

                expenseCard.getChildren().add(
                        detail(
                                expense.description()
                                        + " - "
                                        + formatMoney(
                                        expense.estimatedAmount()
                                )
                        )
                );
            }

            content.getChildren().add(
                    expenseCard
            );
        }

        content.getChildren().add(
                detail(
                        "Estimated demonstration prices. "
                                + "Additional travel costs may apply."
                )
        );

        ScrollPane scrollPane =
                new ScrollPane(content);

        scrollPane.setFitToWidth(true);

        scrollPane.getStyleClass()
                .add("form-scroll");

        Scene scene = new Scene(
                scrollPane, 850, 700
        );

        scene.getStylesheets().add(
                getClass()
                        .getResource("/css/style.css")
                        .toExternalForm()
        );

        Stage stage = new Stage();

        stage.setTitle("TravAI - Saved itinerary");

        stage.initOwner(
                plansContainer.getScene().getWindow()
        );

        stage.initModality(
                Modality.WINDOW_MODAL
        );

        stage.setScene(scene);

        stage.showAndWait();
    }

    private void deletePlan(TravelPlan plan) {

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.initOwner(
                plansContainer.getScene().getWindow()
        );

        confirmation.setTitle("Delete travel plan");

        confirmation.setHeaderText(
                "Delete "
                        + plan.getProfileType().name()
                        + " plan?"
        );

        confirmation.setContentText(
                "The saved itinerary and its related "
                        + "expenses will be permanently deleted. "
                        + "The original trip will remain."
        );

        confirmation.getButtonTypes().setAll(
                ButtonType.YES,
                ButtonType.CANCEL
        );

        DialogUtil.applyDarkTheme(confirmation);

        boolean confirmed =
                confirmation.showAndWait()

                        .filter(button ->
                                button == ButtonType.YES)

                        .isPresent();

        if (!confirmed) {
            return;
        }

        try {

            if (travelPlanService.deletePlan(
                    plan.getId()
            )) {

                refreshPlans();

                statusLabel.setStyle(
                        "-fx-text-fill: #4ade80;"
                );

                statusLabel.setText(
                        "Travel plan deleted successfully."
                );

            } else {

                statusLabel.setStyle(
                        "-fx-text-fill: #f87171;"
                );

                statusLabel.setText(
                        "Unable to delete travel plan."
                );
            }

        } catch (SQLException e) {

            statusLabel.setStyle(
                    "-fx-text-fill: #f87171;"
            );

            statusLabel.setText(
                    "Database error."
            );

            e.printStackTrace();
        }
    }

    private Label detail(String text) {

        Label label = new Label(text);

        label.getStyleClass()
                .add("trip-detail");

        label.setWrapText(true);

        return label;
    }

    private String formatMoney(
            BigDecimal amount
    ) {

        return NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("hu-HU")
        ).format(amount) + " Ft";
    }


    private void revalidatePlan(TravelPlan plan) {

        try {

            ValidationResult result =
                    travelPlanService.revalidatePlan(
                            plan.getId()
                    );

            refreshPlans();

            Alert alert = new Alert(
                    result.isValid()
                            ? Alert.AlertType.INFORMATION
                            : Alert.AlertType.WARNING
            );

            alert.setTitle("Plan validation");

            alert.setHeaderText(
                    result.isValid()
                            ? "Travel plan is valid."
                            : "Travel plan is invalid."
            );

            alert.setContentText(
                    result.isValid()
                            ? "All planning requirements are satisfied."
                            : result.getErrorMessage()
            );

            DialogUtil.applyDarkTheme(alert);

            alert.showAndWait();

        } catch (Exception e) {

            statusLabel.setText(
                    "Unable to validate travel plan: "
                            + e.getMessage()
            );

            statusLabel.setStyle(
                    "-fx-text-fill: #f87171;"
            );
        }
    }


    private void editItinerary(TravelPlan plan) {

        Dialog<ItineraryItem> dialog = new Dialog<>();

        dialog.setTitle("Edit itinerary");

        dialog.setHeaderText(
                "Select an activity to remove."
        );

        ListView<ItineraryItem> activityList =
                new ListView<>();

        activityList.setPrefSize(550, 350);

        for (ItineraryDay day : plan.getDays()) {

            activityList.getItems().addAll(
                    day.getItems()
            );
        }

        activityList.setCellFactory(list ->
                new ListCell<>() {

                    @Override
                    protected void updateItem(
                            ItineraryItem item,
                            boolean empty
                    ) {

                        super.updateItem(item, empty);

                        if (empty || item == null) {

                            setText(null);

                        } else {

                            String date = plan.getDays().stream()
                                    .filter(day ->
                                            day.getItems().contains(item))
                                    .map(day ->
                                            day.getDate().toString())
                                    .findFirst()
                                    .orElse("");

                            setText(
                                    date + " | "
                                            + item.startTime()
                                            + " - "
                                            + item.endTime()
                                            + " | "
                                            + item.name()
                            );
                        }
                    }
                });

        dialog.getDialogPane().setContent(activityList);

        ButtonType removeButton = new ButtonType(
                "Remove activity",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                removeButton,
                ButtonType.CANCEL
        );

        dialog.getDialogPane()
                .lookupButton(removeButton)
                .disableProperty()
                .bind(
                        activityList.getSelectionModel()
                                .selectedItemProperty()
                                .isNull()
                );

        dialog.setResultConverter(button ->
                button == removeButton
                        ? activityList.getSelectionModel()
                        .getSelectedItem()
                        : null
        );

        DialogUtil.applyDarkTheme(dialog);

        dialog.showAndWait().ifPresent(item -> {

            try {

                travelPlanService.removeActivity(
                        plan.getId(),
                        item.id()
                );

                refreshPlans();

                statusLabel.setText(
                        "Itinerary updated successfully."
                );

                statusLabel.setStyle(
                        "-fx-text-fill: #4ade80;"
                );

            } catch (Exception e) {

                Alert alert = new Alert(
                        Alert.AlertType.WARNING
                );

                alert.setTitle("Unable to edit itinerary");

                alert.setHeaderText(
                        "The modification could not be saved."
                );

                alert.setContentText(e.getMessage());

                DialogUtil.applyDarkTheme(alert);

                alert.showAndWait();
            }
        });
    }


    private void exportPlan(
            TravelPlan plan,
            boolean pdf
    ) {

        String extension = pdf ? ".pdf" : ".csv";

        FileChooser chooser = new FileChooser();

        chooser.setTitle(
                pdf
                        ? "Export travel plan to PDF"
                        : "Export travel plan to CSV"
        );

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        pdf ? "PDF document" : "CSV file",
                        "*" + extension
                )
        );

        String fileName = plan.getTrip().getName()

                .replaceAll(
                        "[^\\p{L}\\p{N}_-]",
                        "_"
                )

                + "_" + plan.getProfileType().name()
                + extension;

        chooser.setInitialFileName(fileName);

        File documents = new File(
                System.getProperty("user.home"),
                "Documents"
        );

        if (documents.isDirectory()) {

            chooser.setInitialDirectory(documents);
        }

        File file = chooser.showSaveDialog(
                plansContainer.getScene().getWindow()
        );

        if (file == null) {
            return;
        }

        if (!file.getName()
                .toLowerCase(java.util.Locale.ROOT)
                .endsWith(extension)) {

            file = new File(
                    file.getAbsolutePath() + extension
            );

            if (file.exists()) {

                Alert overwrite = new Alert(
                        Alert.AlertType.CONFIRMATION,
                        "The file already exists. Replace it?",
                        ButtonType.YES,
                        ButtonType.CANCEL
                );

                hu.travai.util.DialogUtil
                        .applyDarkTheme(overwrite);

                if (overwrite.showAndWait()
                        .orElse(ButtonType.CANCEL)
                        != ButtonType.YES) {

                    return;
                }
            }
        }

        try {

            // Reload the current saved plan from the database.

            TravelPlan latestPlan =
                    travelPlanService.getPlan(
                            plan.getId()
                    );

            if (pdf) {

                exportService.exportToPDF(
                        latestPlan,
                        file.toPath()
                );

            } else {

                exportService.exportToCSV(
                        latestPlan,
                        file.toPath()
                );
            }

            statusLabel.setStyle(
                    "-fx-text-fill: #4ade80;"
            );

            statusLabel.setText(
                    "Travel plan exported successfully."
            );

            Alert alert = new Alert(
                    Alert.AlertType.INFORMATION
            );

            alert.setTitle("Export completed");

            alert.setHeaderText(
                    "Travel plan exported successfully."
            );

            alert.setContentText(
                    "Saved to:\n"
                            + file.getAbsolutePath()
            );

            hu.travai.util.DialogUtil
                    .applyDarkTheme(alert);

            alert.showAndWait();

        } catch (IOException
                 | java.sql.SQLException
                 | RuntimeException e) {

            statusLabel.setStyle(
                    "-fx-text-fill: #f87171;"
            );

            statusLabel.setText(
                    "Export failed: " + e.getMessage()
            );

            e.printStackTrace();

            Alert alert = new Alert(
                    Alert.AlertType.ERROR
            );

            alert.setTitle("Export failed");

            alert.setHeaderText(
                    "Unable to export travel plan."
            );

            alert.setContentText(e.getMessage());

            hu.travai.util.DialogUtil
                    .applyDarkTheme(alert);

            alert.showAndWait();
        }
    }

}
