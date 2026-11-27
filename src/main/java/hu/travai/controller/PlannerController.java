
package hu.travai.controller;

import hu.travai.model.*;
import hu.travai.optimization.*;
import hu.travai.service.*;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.concurrent.Task;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.*;

public class PlannerController {

    @FXML
    private ComboBox<Trip> tripBox;

    @FXML
    private Label budgetLabel;

    @FXML
    private Label durationLabel;

    @FXML
    private Label destinationLabel;

    @FXML
    private VBox preferenceContainer;

    @FXML
    private Spinner<Integer> dailyMinutesSpinner;

    @FXML
    private Spinner<Integer> transferMinutesSpinner;

    @FXML
    private TextField maxTransportField;

    @FXML
    private CheckBox accommodationCheckBox;

    @FXML
    private ListView<Attraction> requiredList;

    @FXML
    private ListView<Attraction> excludedList;

    @FXML
    private VBox resultsContainer;

    @FXML
    private Label statusLabel;

    @FXML
    private Button generateButton;

    @FXML
    private Button saveButton;

    @FXML
    private Label aiStatusLabel;

    @FXML
    private Label aiMessageLabel;

    @FXML
    private TextArea aiPromptArea;

    @FXML
    private Button checkAIButton;

    @FXML
    private Button analyzeAIButton;

    @FXML
    private ProgressIndicator aiProgressIndicator;

    private TripService tripService;
    private TripSettingsService settingsService;
    private PlanningService planningService;
    private TravelPlanService travelPlanService;
    private AIService aiService;

    private boolean aiBusy = false;

    private final BudgetService budgetService =
            new BudgetService();

    private final Map<AttractionCategory, Slider>
            preferenceSliders = new LinkedHashMap<>();

    private boolean settingsLoaded = false;

    @FXML
    private void initialize() {

        dailyMinutesSpinner.setValueFactory(
                new SpinnerValueFactory
                        .IntegerSpinnerValueFactory(
                        1, 1440, 480, 15
                )
        );

        transferMinutesSpinner.setValueFactory(
                new SpinnerValueFactory
                        .IntegerSpinnerValueFactory(
                        0, 1440, 30, 5
                )
        );

        requiredList.getSelectionModel()
                .setSelectionMode(
                        SelectionMode.MULTIPLE
                );

        excludedList.getSelectionModel()
                .setSelectionMode(
                        SelectionMode.MULTIPLE
                );

        generateButton.setDisable(true);
        saveButton.setDisable(true);
        analyzeAIButton.setDisable(true);
    }

    public void initializeModule(
            TripService tripService,
            TripSettingsService settingsService,
            PlanningService planningService,
            TravelPlanService travelPlanService,
            AIService aiService
    ) {

        this.tripService = tripService;
        this.settingsService = settingsService;
        this.planningService = planningService;
        this.travelPlanService = travelPlanService;
        this.aiService = aiService;

        try {

            tripBox.getItems().setAll(
                    tripService.getTrips()
            );

            if (tripBox.getItems().isEmpty()) {

                showError(
                        "Create a trip before generating travel plans."
                );

                return;
            }

            tripBox.getSelectionModel().selectFirst();

            loadSelectedTrip();

        } catch (SQLException e) {

            showError("Unable to load trips.");
            e.printStackTrace();
        }
    }


    @FXML
    private void handleAnalyzeAI() {

        if (aiBusy || aiService == null) {
            return;
        }

        Trip trip = tripBox.getValue();

        if (trip == null || !settingsLoaded) {

            showAIMessage(
                    "Please select a valid trip.",
                    false
            );

            return;
        }

        String input = aiPromptArea.getText().trim();

        if (input.isBlank()) {

            showAIMessage(
                    "Please describe your travel preferences.",
                    false
            );

            return;
        }

        if (input.length() > 2000) {

            showAIMessage(
                    "Please use a maximum of 2000 characters.",
                    false
            );

            return;
        }

        long tripId = trip.getId();

        List<AttractionCategory> categories =
                List.copyOf(
                        preferenceSliders.keySet()
                );

        if (categories.isEmpty()) {

            showAIMessage(
                    "No preference categories are available.",
                    false
            );

            return;
        }

        aiMessageLabel.setStyle(
                "-fx-text-fill: #60a5fa;"
        );

        aiMessageLabel.setText(
                "AI is analyzing your preferences..."
        );

        runAITask(
                () -> {

                    if (!aiService.isAvailable()) {

                        throw new IOException(
                                "Ollama or the required model "
                                        + "is unavailable."
                        );
                    }

                    return aiService.interpretPreferences(
                            tripId,
                            input,
                            categories
                    );
                },

                preferences -> {

                    Trip selected = tripBox.getValue();

                    if (selected == null
                            || selected.getId() != tripId) {

                        return;
                    }

                    Map<Long, Double> weights =
                            new HashMap<>();

                    for (Preference preference : preferences) {

                        weights.put(
                                preference.category().id(),
                                preference.weight()
                        );
                    }

                    preferenceSliders.forEach(
                            (category, slider) -> {

                                double weight =
                                        weights.getOrDefault(
                                                category.id(),
                                                0.5
                                        );

                                slider.setValue(
                                        weight * 100
                                );
                            }
                    );

                    resultsContainer.getChildren().clear();

                    statusLabel.setText("");

                    aiStatusLabel.setStyle(
                            "-fx-text-fill: #4ade80;"
                    );

                    aiStatusLabel.setText(
                            "AI connected - "
                                    + aiService.getModelName()
                    );

                    showAIMessage(
                            "AI preferences applied successfully. "
                                    + "Review them before generating plans.",
                            true
                    );
                }
        );
    }


    @FXML
    private void handleTripChanged() {

        if (settingsService != null) {
            loadSelectedTrip();
        }
    }

    private void loadSelectedTrip() {

        Trip trip = tripBox.getValue();

        settingsLoaded = false;
        analyzeAIButton.setDisable(true);
        aiMessageLabel.setText("");

        generateButton.setDisable(true);
        saveButton.setDisable(true);

        resultsContainer.getChildren().clear();
        preferenceContainer.getChildren().clear();
        preferenceSliders.clear();

        requiredList.getItems().clear();
        excludedList.getItems().clear();

        statusLabel.setText("");

        if (trip == null) {
            return;
        }

        budgetLabel.setText(
                formatMoney(trip.getBudget())
        );

        destinationLabel.setText(
                trip.getDestination().toString()
        );

        durationLabel.setText(
                trip.getTravelerCount()
                        + " traveler(s) / "
                        + trip.getDurationDays()
                        + " day(s)"
        );

        try {

            loadPreferences(trip);
            loadConstraints(trip);

            settingsLoaded = true;

            generateButton.setDisable(false);
            saveButton.setDisable(false);
            analyzeAIButton.setDisable(false);

        } catch (SQLException | IllegalArgumentException e) {

            showError("Unable to load trip settings.");
            e.printStackTrace();
        }
    }

    private void loadPreferences(Trip trip)
            throws SQLException {

        List<AttractionCategory> categories =
                settingsService.getCategories();

        Map<Long, Double> savedWeights =
                new HashMap<>();

        for (Preference preference :
                settingsService.getPreferences(
                        trip.getId()
                )) {

            savedWeights.put(
                    preference.category().id(),
                    preference.weight()
            );
        }

        for (AttractionCategory category : categories) {

            double weight = savedWeights.getOrDefault(
                    category.id(),
                    0.5
            );

            Slider slider = new Slider(
                    0, 100, weight * 100
            );

            slider.setBlockIncrement(5);

            slider.setMaxWidth(Double.MAX_VALUE);

            Label categoryLabel =
                    new Label(category.name());

            categoryLabel.getStyleClass()
                    .add("field-label");

            Label valueLabel = new Label(
                    Math.round(slider.getValue()) + "%"
            );

            valueLabel.getStyleClass()
                    .add("trip-budget");

            slider.valueProperty().addListener(
                    (observable, oldValue, newValue) ->
                            valueLabel.setText(
                                    Math.round(
                                            newValue.doubleValue()
                                    ) + "%"
                            )
            );

            Region spacer = new Region();

            HBox.setHgrow(
                    spacer,
                    Priority.ALWAYS
            );

            HBox header = new HBox(
                    10,
                    categoryLabel,
                    spacer,
                    valueLabel
            );

            header.setAlignment(Pos.CENTER_LEFT);

            VBox row = new VBox(
                    6,
                    header,
                    slider
            );

            preferenceContainer.getChildren()
                    .add(row);

            preferenceSliders.put(
                    category,
                    slider
            );
        }
    }

    private void loadConstraints(Trip trip)
            throws SQLException {

        List<Attraction> attractions =
                settingsService.getAttractions(
                        trip.getId()
                );

        requiredList.getItems().setAll(attractions);
        excludedList.getItems().setAll(attractions);

        PlanningRules rules =
                PlanningRules.fromConstraints(
                        settingsService.getConstraints(
                                trip.getId()
                        )
                );

        dailyMinutesSpinner.getValueFactory()
                .setValue(rules.getMaxDailyMinutes());

        transferMinutesSpinner.getValueFactory()
                .setValue(rules.getMinTransferMinutes());

        accommodationCheckBox.setSelected(
                rules.isAccommodationRequired()
        );

        maxTransportField.setText(
                rules.getMaxTransportMinutes()
                        == Integer.MAX_VALUE
                        ? ""
                        : String.valueOf(
                        rules.getMaxTransportMinutes()
                )
        );

        for (int i = 0;
             i < attractions.size();
             i++) {

            long id = attractions.get(i).id();

            if (rules.getMustVisitAttractions()
                    .contains(id)) {

                requiredList.getSelectionModel()
                        .select(i);
            }

            if (rules.getExcludedAttractions()
                    .contains(id)) {

                excludedList.getSelectionModel()
                        .select(i);
            }
        }
    }

    private List<Preference> collectPreferences(
            long tripId
    ) {

        List<Preference> preferences =
                new ArrayList<>();

        preferenceSliders.forEach(
                (category, slider) ->

                        preferences.add(
                                new Preference(
                                        0,
                                        tripId,
                                        category,
                                        slider.getValue()
                                                / 100.0
                                )
                        )
        );

        return preferences;
    }

    private List<TravelConstraint> collectConstraints(
            long tripId
    ) {

        List<TravelConstraint> constraints =
                new ArrayList<>();

        constraints.add(
                createConstraint(
                        tripId,
                        ConstraintType.MAX_DAILY_MINUTES,
                        dailyMinutesSpinner.getValue()
                                .toString()
                )
        );

        constraints.add(
                createConstraint(
                        tripId,
                        ConstraintType.MIN_TRANSFER_MINUTES,
                        transferMinutesSpinner.getValue()
                                .toString()
                )
        );

        constraints.add(
                createConstraint(
                        tripId,
                        ConstraintType.REQUIRE_ACCOMMODATION,
                        String.valueOf(
                                accommodationCheckBox.isSelected()
                        )
                )
        );

        String maxTransport =
                maxTransportField.getText().trim();

        if (!maxTransport.isEmpty()) {

            constraints.add(
                    createConstraint(
                            tripId,
                            ConstraintType.MAX_TRANSPORT_MINUTES,
                            maxTransport
                    )
            );
        }

        for (Attraction attraction :
                requiredList.getSelectionModel()
                        .getSelectedItems()) {

            constraints.add(
                    createConstraint(
                            tripId,
                            ConstraintType.MUST_VISIT_ATTRACTION,
                            String.valueOf(attraction.id())
                    )
            );
        }

        for (Attraction attraction :
                excludedList.getSelectionModel()
                        .getSelectedItems()) {

            constraints.add(
                    createConstraint(
                            tripId,
                            ConstraintType.EXCLUDE_ATTRACTION,
                            String.valueOf(attraction.id())
                    )
            );
        }

        return constraints;
    }

    private TravelConstraint createConstraint(
            long tripId,
            ConstraintType type,
            String value
    ) {

        return new TravelConstraint(
                0,
                tripId,
                type.name(),
                value
        );
    }

    private boolean saveCurrentSettings() {

        Trip trip = tripBox.getValue();

        if (trip == null || !settingsLoaded) {

            showError("Please select a valid trip.");
            return false;
        }

        try {

            settingsService.saveSettings(
                    trip.getId(),
                    collectPreferences(trip.getId()),
                    collectConstraints(trip.getId())
            );

            return true;

        } catch (IllegalArgumentException e) {

            showError(e.getMessage());

        } catch (SQLException e) {

            showError("Unable to save settings.");
            e.printStackTrace();

        } catch (SecurityException e) {

            showError("Trip access denied.");
        }

        return false;
    }

    @FXML
    private void handleSaveSettings() {

        if (saveCurrentSettings()) {

            resultsContainer.getChildren().clear();

            showSuccess(
                    "Travel settings saved successfully."
            );
        }
    }

    @FXML
    private void handleResetPreferences() {

        if (aiBusy) {
            return;
        }

        preferenceSliders.values()
                .forEach(slider ->
                        slider.setValue(50)
                );

        resultsContainer.getChildren().clear();
        statusLabel.setText("");
    }

    @FXML
    private void handleClearRequired() {

        requiredList.getSelectionModel()
                .clearSelection();
    }

    @FXML
    private void handleClearExcluded() {

        excludedList.getSelectionModel()
                .clearSelection();
    }

    @FXML
    private void handleGenerate() {

        resultsContainer.getChildren().clear();

        if (!saveCurrentSettings()) {
            return;
        }

        Trip trip = tripBox.getValue();

        try {

            OptimizationResult result =
                    planningService.generatePlans(
                            trip.getId()
                    );

            if (!result.hasValidPlans()) {

                showError(
                        String.join(
                                "\n",
                                result.messages()
                        )
                );

                return;
            }

            for (TravelPlan plan : result.plans()) {

                resultsContainer.getChildren()
                        .add(createPlanCard(plan));
            }

            if (result.hasAllProfiles()) {

                showSuccess(
                        "All three travel profiles generated successfully."
                );

            } else {

                showError(
                        String.join(
                                "\n",
                                result.messages()
                        )
                );
            }

        } catch (SQLException e) {

            showError("Unable to generate travel plans.");
            e.printStackTrace();

        } catch (IllegalArgumentException
                 | SecurityException e) {

            showError(e.getMessage());
        }
    }


    @FXML
    private void handleCheckAI() {

        if (aiService == null || aiBusy) {
            return;
        }

        aiStatusLabel.setStyle(
                "-fx-text-fill: #fbbf24;"
        );

        aiStatusLabel.setText(
                "Checking AI connection..."
        );

        aiMessageLabel.setText("");

        runAITask(
                () -> aiService.isAvailable(),

                available -> {

                    if (available) {

                        aiStatusLabel.setStyle(
                                "-fx-text-fill: #4ade80;"
                        );

                        aiStatusLabel.setText(
                                "AI connected - "
                                        + aiService.getModelName()
                        );

                        showAIMessage(
                                "Local AI model is ready.",
                                true
                        );

                    } else {

                        aiStatusLabel.setStyle(
                                "-fx-text-fill: #f87171;"
                        );

                        aiStatusLabel.setText(
                                "AI unavailable"
                        );

                        showAIMessage(
                                "Start Ollama and verify that "
                                        + aiService.getModelName()
                                        + " is installed. "
                                        + "Offline planning remains available.",
                                false
                        );
                    }
                }
        );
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
                plan.getProfileType().name()
        );

        title.getStyleClass().add("section-title");

        Label cost = new Label(
                formatMoney(plan.getTotalCost())
        );

        cost.getStyleClass().add("stat-value");

        Label score = new Label(
                String.format(
                        Locale.ENGLISH,
                        "Profile score: %.3f",
                        plan.getScore()
                )
        );

        score.getStyleClass().add("subtitle");

        Label remaining = createDetailLabel(
                "Remaining budget: "
                        + formatMoney(
                        budgetService
                                .calculateRemainingBudget(plan)
                )
        );

        Label accommodation = createDetailLabel(
                "Accommodation: "
                        + (plan.getAccommodation() == null
                        ? "Not required"
                        : plan.getAccommodation().name())
        );

        Label transport = createDetailLabel(
                "Transport: "
                        + plan.getTransportOptions().stream()
                        .map(TransportOption::name)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("None")
        );

        Label activities = createDetailLabel(
                "Attractions: "
                        + plan.getAttractionCount()
        );

        Label budgetUsage = createDetailLabel(
                "Budget usage: "
                        + budgetService
                        .calculateBudgetUsage(plan)
                        .toPlainString()
                        + "%"
        );

        ProgressBar progress = new ProgressBar(
                plan.getTotalCost()
                        .divide(
                                plan.getTrip().getBudget(),
                                java.math.MathContext.DECIMAL64
                        )
                        .doubleValue()
        );

        progress.setMaxWidth(Double.MAX_VALUE);

        // View itinerary

        Button detailsButton =
                new Button("View itinerary");

        detailsButton.getStyleClass()
                .add("secondary-button");

        detailsButton.setOnAction(
                event -> showPlanDetails(plan)
        );

        // Save plan

        Button savePlanButton =
                new Button("Save plan");

        savePlanButton.getStyleClass()
                .add("primary-button");

        savePlanButton.setOnAction(event -> {

            if (aiBusy) {
                return;
            }

            try {

                travelPlanService.savePlan(plan);

                savePlanButton.setText("Saved");

                savePlanButton.setDisable(true);

                showSuccess(
                        plan.getProfileType().name()
                                + " plan saved successfully."
                );

            } catch (IllegalArgumentException
                     | SecurityException e) {

                showError(e.getMessage());

            } catch (SQLException e) {

                showError("Unable to save travel plan.");

                e.printStackTrace();
            }
        });

        // Explain with AI

        Button explainButton =
                new Button("Explain with AI");

        explainButton.getStyleClass()
                .add("ai-button");

        explainButton.setOnAction(
                event -> handleExplainPlan(plan)
        );

        FlowPane actions = new FlowPane(
                12,
                10
        );

        actions.setAlignment(Pos.CENTER_LEFT);

        actions.getChildren().addAll(
                detailsButton,
                savePlanButton,
                explainButton
        );

        card.getChildren().addAll(
                title,
                cost,
                score,
                remaining,
                accommodation,
                transport,
                activities,
                budgetUsage,
                progress,
                new Separator(),
                actions
        );

        return card;
    }



    private void handleExplainPlan(TravelPlan plan) {

        if (aiBusy || aiService == null) {
            return;
        }

        aiMessageLabel.setStyle(
                "-fx-text-fill: #60a5fa;"
        );

        aiMessageLabel.setText(
                "AI is analyzing the selected travel plan..."
        );

        runAITask(
                () -> {

                    if (!aiService.isAvailable()) {

                        throw new IOException(
                                "Local AI is unavailable."
                        );
                    }

                    return aiService.explainPlan(plan);
                },

                explanation -> {

                    showAIMessage(
                            "AI explanation generated successfully.",
                            true
                    );

                    showAIExplanation(
                            plan,
                            explanation
                    );
                }
        );
    }


    private void showAIExplanation(
            TravelPlan plan,
            String explanation
    ) {

        VBox content = new VBox(18);

        content.setPadding(new Insets(25));

        content.getStyleClass()
                .add("root-container");

        Label title = new Label(
                "AI Plan Explanation"
        );

        title.getStyleClass()
                .add("ai-section-title");

        Label profile = new Label(
                plan.getProfileType().name()
                        + " - "
                        + plan.getTrip().getName()
        );

        profile.getStyleClass()
                .add("section-title");

        profile.setWrapText(true);

        Label modelLabel = new Label(
                "Generated by "
                        + aiService.getModelName()
        );

        modelLabel.getStyleClass()
                .add("subtitle");

        TextArea explanationArea =
                new TextArea(explanation);

        explanationArea.setEditable(false);

        explanationArea.setWrapText(true);

        explanationArea.getStyleClass()
                .add("ai-text-area");

        VBox.setVgrow(
                explanationArea,
                Priority.ALWAYS
        );

        Label disclaimer = new Label(
                "AI-generated explanation. "
                        + "Travel prices and availability "
                        + "are estimates. Verify important "
                        + "details before traveling."
        );

        disclaimer.getStyleClass()
                .add("subtitle");

        disclaimer.setWrapText(true);

        Button closeButton = new Button("Close");

        closeButton.getStyleClass()
                .add("secondary-button");

        Button copyButton = new Button("Copy text");

        copyButton.getStyleClass()
                .add("primary-button");

        copyButton.setOnAction(event -> {

            javafx.scene.input.ClipboardContent
                    clipboardContent =
                    new javafx.scene.input.ClipboardContent();

            clipboardContent.putString(explanation);

            boolean copied =
                    javafx.scene.input.Clipboard
                            .getSystemClipboard()
                            .setContent(clipboardContent);

            copyButton.setText(
                    copied ? "Copied" : "Copy failed"
            );
        });

        HBox buttons = new HBox(
                12,
                copyButton,
                closeButton
        );

        buttons.setAlignment(Pos.CENTER_RIGHT);

        content.getChildren().addAll(
                title,
                profile,
                modelLabel,
                new Separator(),
                explanationArea,
                disclaimer,
                buttons
        );

        Scene scene = new Scene(
                content,
                800,
                600
        );

        scene.getStylesheets().add(
                getClass()
                        .getResource("/css/style.css")
                        .toExternalForm()
        );

        Stage stage = new Stage();

        stage.setTitle(
                "TravAI - AI Plan Explanation"
        );

        stage.initOwner(
                tripBox.getScene().getWindow()
        );

        stage.initModality(
                Modality.WINDOW_MODAL
        );

        closeButton.setOnAction(
                event -> stage.close()
        );

        stage.setScene(scene);

        stage.setMinWidth(600);
        stage.setMinHeight(450);

        stage.showAndWait();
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

                createDetailLabel(
                        "Destination: "
                                + plan.getTrip().getDestination()
                ),

                createDetailLabel(
                        "Total estimated cost: "
                                + formatMoney(plan.getTotalCost())
                ),

                createDetailLabel(
                        "Accommodation: "
                                + formatMoney(
                                budgetService
                                        .calculateAccommodationCost(plan)
                        )
                ),

                createDetailLabel(
                        "Transport: "
                                + formatMoney(
                                budgetService
                                        .calculateTransportCost(plan)
                        )
                ),

                createDetailLabel(
                        "Activities: "
                                + formatMoney(
                                budgetService
                                        .calculateActivityCost(plan)
                        )
                ),

                new Separator()
        );

        int dayNumber = 1;

        for (ItineraryDay day : plan.getDays()) {

            VBox dayCard = new VBox(12);

            dayCard.getStyleClass().add("stat-card");

            Label dayTitle = new Label(
                    "Day " + dayNumber++
                            + " - " + day.getDate()
            );

            dayTitle.getStyleClass()
                    .add("section-title");

            dayCard.getChildren().add(dayTitle);

            if (day.getItems().isEmpty()) {

                dayCard.getChildren().add(
                        createDetailLabel(
                                "Free time / No scheduled activities"
                        )
                );
            }

            for (ItineraryItem item : day.getItems()) {

                Label time = new Label(
                        item.startTime()
                                + " - "
                                + item.endTime()
                );

                time.getStyleClass()
                        .add("trip-budget");

                Label name =
                        createDetailLabel(item.name());

                Label price = createDetailLabel(
                        formatMoney(item.cost())
                );

                Region spacer = new Region();

                HBox.setHgrow(
                        spacer,
                        Priority.ALWAYS
                );

                HBox itemRow = new HBox(
                        15,
                        time,
                        name,
                        spacer,
                        price
                );

                itemRow.setAlignment(Pos.CENTER_LEFT);

                dayCard.getChildren().add(itemRow);
            }

            dayCard.getChildren().addAll(
                    new Separator(),

                    createDetailLabel(
                            "Activity time: "
                                    + day.getUsedMinutes()
                                    + " min"
                    ),

                    createDetailLabel(
                            "Daily activity cost: "
                                    + formatMoney(day.getTotalCost())
                    )
            );

            content.getChildren().add(dayCard);
        }

        Label disclaimer = createDetailLabel(
                "Estimated demonstration prices. "
                        + "Meals and other additional expenses "
                        + "are not automatically included."
        );

        disclaimer.setWrapText(true);

        content.getChildren().add(disclaimer);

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

        stage.setTitle("TravAI - Travel itinerary");

        stage.initOwner(
                tripBox.getScene().getWindow()
        );

        stage.initModality(
                Modality.WINDOW_MODAL
        );

        stage.setScene(scene);
        stage.showAndWait();
    }

    private Label createDetailLabel(String text) {

        Label label = new Label(text);

        label.getStyleClass()
                .add("trip-detail");

        label.setWrapText(true);

        return label;
    }

    private String formatMoney(BigDecimal amount) {

        return NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("hu-HU")
        ).format(amount) + " Ft";
    }

    private void showError(String message) {

        statusLabel.setStyle(
                "-fx-text-fill: #f87171;"
        );

        statusLabel.setText(message);
    }

    private void showSuccess(String message) {

        statusLabel.setStyle(
                "-fx-text-fill: #4ade80;"
        );

        statusLabel.setText(message);
    }


    private void setAIBusy(boolean busy) {

        aiBusy = busy;

        checkAIButton.setDisable(busy);
        analyzeAIButton.setDisable(busy || !settingsLoaded);

        aiPromptArea.setDisable(busy);
        tripBox.setDisable(busy);

        preferenceContainer.setDisable(busy);

        generateButton.setDisable(
                busy || !settingsLoaded
        );

        saveButton.setDisable(
                busy || !settingsLoaded
        );

        aiProgressIndicator.setVisible(busy);
        aiProgressIndicator.setManaged(busy);
    }

    private <T> void runAITask(
            Callable<T> operation,
            Consumer<T> onSuccess
    ) {

        if (aiBusy) {
            return;
        }

        setAIBusy(true);

        Task<T> task = new Task<>() {

            @Override
            protected T call() throws Exception {

                return operation.call();
            }
        };

        task.setOnSucceeded(event -> {

            setAIBusy(false);

            if (tripBox.getScene() != null) {

                onSuccess.accept(
                        task.getValue()
                );
            }
        });

        task.setOnFailed(event -> {

            setAIBusy(false);

            if (tripBox.getScene() == null) {
                return;
            }

            Throwable error = task.getException();

            showAIMessage(
                    "AI operation failed: "
                            + (error == null
                            ? "Unknown error"
                            : error.getMessage()),
                    false
            );

            if (error != null) {
                error.printStackTrace();
            }
        });

        task.setOnCancelled(event -> {

            setAIBusy(false);
        });

        Thread thread = new Thread(
                task,
                "travai-ai-worker"
        );

        thread.setDaemon(true);
        thread.start();
    }

    private void showAIMessage(
            String message,
            boolean success
    ) {

        aiMessageLabel.setStyle(
                success
                        ? "-fx-text-fill: #4ade80;"
                        : "-fx-text-fill: #f87171;"
        );

        aiMessageLabel.setText(message);
    }

}
