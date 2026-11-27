
package hu.travai.controller;

import hu.travai.TravAIApplication;
import hu.travai.model.Trip;
import hu.travai.service.AuthService;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DashboardController {

    // ========================================
    // FXML COMPONENTS
    // ========================================

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label usernameLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Label pageTitle;

    @FXML
    private VBox dashboardContent;

    @FXML
    private VBox placeholderContent;

    @FXML
    private VBox moduleContent;

    @FXML
    private Label placeholderTitle;

    @FXML
    private Label placeholderDescription;

    @FXML
    private Button adminButton;

    @FXML
    private Label tripCountValue;

    @FXML
    private Label planCountValue;

    @FXML
    private Label totalBudgetValue;

    @FXML
    private VBox recentTripsContainer;

    // ========================================
    // SERVICES AND APPLICATION
    // ========================================

    private AuthService authService;

    private TravAIApplication application;

    // ========================================
    // SESSION INITIALIZATION
    // ========================================

    public void initializeSession(
            AuthService authService,
            TravAIApplication application
    ) {

        this.authService = authService;
        this.application = application;

        String username =
                authService.getCurrentUser()
                        .getUsername();

        welcomeLabel.setText(
                "Welcome, " + username + "!"
        );

        usernameLabel.setText(username);

        roleLabel.setText(
                authService.getCurrentUser()
                        .getRole()
                        .name()
        );

        boolean isAdmin = authService.isAdmin();

        adminButton.setVisible(isAdmin);
        adminButton.setManaged(isAdmin);

        handleDashboard();
    }

    // ========================================
    // DASHBOARD
    // ========================================

    @FXML
    private void handleDashboard() {

        hideModule();

        pageTitle.setText("Dashboard");

        dashboardContent.setVisible(true);
        dashboardContent.setManaged(true);

        placeholderContent.setVisible(false);
        placeholderContent.setManaged(false);

        refreshDashboardStatistics();
    }

    // ========================================
    // MY TRIPS MODULE
    // ========================================

    @FXML
    private void handleMyTrips() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/trips.fxml"
                    )
            );

            Parent view = loader.load();

            TripController controller =
                    loader.getController();

            controller.initializeModule(
                    application.getTripService()
            );

            showModule("My trips", view);

        } catch (Exception e) {

            showPlaceholder(
                    "My trips",
                    "Unable to load trip management."
            );

            e.printStackTrace();
        }
    }

    @FXML
    private void handleNewTrip() {

        handleMyTrips();
    }

    // ========================================
    // AI PLANNER MODULE
    // ========================================

    @FXML
    private void handleAIPlanner() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/planner.fxml"
                    )
            );

            Parent view = loader.load();

            PlannerController controller =
                    loader.getController();

            controller.initializeModule(
                    application.getTripService(),
                    application.getTripSettingsService(),
                    application.getPlanningService(),
                    application.getTravelPlanService(),
                    application.getAIService()
            );

            showModule("AI Planner", view);

        } catch (Exception e) {

            showPlaceholder(
                    "AI Planner",
                    "Unable to load the planning module."
            );

            e.printStackTrace();
        }
    }

    // ========================================
    // SAVED PLANS MODULE
    // ========================================

    @FXML
    private void handleSavedPlans() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/saved-plans.fxml"
                    )
            );

            Parent view = loader.load();

            SavedPlansController controller =
                    loader.getController();

            controller.initializeModule(
                    application.getTravelPlanService()
            );

            showModule("Saved plans", view);

        } catch (Exception e) {

            showPlaceholder(
                    "Saved plans",
                    "Unable to load saved travel plans."
            );

            e.printStackTrace();
        }
    }

    // ========================================
    // EXPENSES MODULE
    // ========================================


    @FXML
    private void handleExpenses() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/expenses.fxml"
                    )
            );

            Parent view = loader.load();

            ExpenseController controller =
                    loader.getController();

            controller.initializeModule(
                    application.getTravelPlanService(),
                    application.getExpenseService()
            );

            showModule("Expenses", view);

        } catch (Exception e) {

            showPlaceholder(
                    "Expenses",
                    "Unable to load expense management."
            );

            e.printStackTrace();
        }
    }


    // ========================================
    // STATISTICS MODULE
    // ========================================


    @FXML
    private void handleStatistics() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/statistics.fxml"
                    )
            );

            Parent view = loader.load();

            StatisticsController controller =
                    loader.getController();

            controller.initializeModule(
                    application.getTravelPlanService()
            );

            showModule("Statistics", view);

        } catch (Exception e) {

            showPlaceholder(
                    "Statistics",
                    "Unable to load travel statistics."
            );

            e.printStackTrace();
        }
    }


    // ========================================
    // PROFILE MODULE
    // ========================================


    @FXML
    private void handleProfile() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/profile.fxml"
                    )
            );

            Parent view = loader.load();

            ProfileController controller =
                    loader.getController();

            controller.initializeModule(
                    authService
            );

            showModule("My profile", view);

        } catch (Exception e) {

            showPlaceholder(
                    "My profile",
                    "Unable to load profile settings."
            );

            e.printStackTrace();
        }
    }


    // ========================================
    // ADMINISTRATION MODULE
    // ========================================


    @FXML
    private void handleAdmin() {

        if (!authService.isAdmin()) {
            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/admin.fxml"
                    )
            );

            Parent view = loader.load();

            AdminController controller =
                    loader.getController();

            controller.initializeModule(
                    application.getAdminService()
            );

            showModule("Administration", view);

        } catch (Exception e) {

            showPlaceholder(
                    "Administration",
                    "Unable to load administration module."
            );

            e.printStackTrace();
        }
    }

    // ========================================
    // LOGOUT
    // ========================================

    @FXML
    private void handleLogout() {

        authService.logout();

        try {

            application.showLogin();

        } catch (Exception e) {

            e.printStackTrace();

            javafx.application.Platform.exit();
        }
    }

    // ========================================
    // MODULE MANAGEMENT
    // ========================================

    private void showModule(
            String title,
            Parent view
    ) {

        dashboardContent.setVisible(false);
        dashboardContent.setManaged(false);

        placeholderContent.setVisible(false);
        placeholderContent.setManaged(false);

        moduleContent.getChildren().setAll(view);

        moduleContent.setVisible(true);
        moduleContent.setManaged(true);

        pageTitle.setText(title);
    }

    private void hideModule() {

        moduleContent.setVisible(false);
        moduleContent.setManaged(false);

        moduleContent.getChildren().clear();
    }

    private void showPlaceholder(
            String title,
            String description
    ) {

        hideModule();

        pageTitle.setText(title);

        dashboardContent.setVisible(false);
        dashboardContent.setManaged(false);

        placeholderContent.setVisible(true);
        placeholderContent.setManaged(true);

        placeholderTitle.setText(title);

        placeholderDescription.setText(
                description
        );
    }

    // ========================================
    // DASHBOARD STATISTICS
    // ========================================

    private void refreshDashboardStatistics() {

        recentTripsContainer.getChildren().clear();

        try {

            // Saved travel plans

            planCountValue.setText(
                    String.valueOf(
                            application
                                    .getTravelPlanService()
                                    .countPlans()
                    )
            );

            // User trips

            List<Trip> trips =
                    application
                            .getTripService()
                            .getTrips();

            tripCountValue.setText(
                    String.valueOf(trips.size())
            );

            // Total budget

            BigDecimal totalBudget = trips.stream()
                    .map(Trip::getBudget)
                    .reduce(
                            BigDecimal.ZERO,
                            BigDecimal::add
                    );

            NumberFormat formatter =
                    NumberFormat.getIntegerInstance(
                            Locale.forLanguageTag("hu-HU")
                    );

            totalBudgetValue.setText(
                    formatter.format(totalBudget)
                            + " Ft"
            );

            // Empty state

            if (trips.isEmpty()) {

                Label emptyLabel =
                        new Label("No trips yet");

                emptyLabel.getStyleClass()
                        .add("section-title");

                Label description = new Label(
                        "Your upcoming adventures will appear here."
                );

                description.getStyleClass()
                        .add("subtitle");

                description.setWrapText(true);

                recentTripsContainer.getChildren()
                        .addAll(
                                emptyLabel,
                                description
                        );

                return;
            }

            // Display the three most recently created trips

            trips.stream()
                    .sorted(
                            Comparator
                                    .comparingLong(
                                            Trip::getId
                                    )
                                    .reversed()
                    )
                    .limit(3)
                    .forEach(trip -> {

                        Label name = new Label(
                                trip.getName()
                        );

                        name.getStyleClass()
                                .add("section-title");

                        name.setWrapText(true);

                        Label details = new Label(
                                trip.getDestination()
                                        + " | "
                                        + trip.getStartDate()
                                        + " | "
                                        + formatter.format(
                                        trip.getBudget()
                                )
                                        + " Ft"
                        );

                        details.getStyleClass()
                                .add("subtitle");

                        details.setWrapText(true);

                        VBox item = new VBox(
                                6,
                                name,
                                details
                        );

                        recentTripsContainer
                                .getChildren()
                                .add(item);
                    });

        } catch (SQLException e) {

            tripCountValue.setText("N/A");

            planCountValue.setText("N/A");

            totalBudgetValue.setText("N/A");

            Label errorLabel = new Label(
                    "Unable to load dashboard statistics."
            );

            errorLabel.getStyleClass()
                    .add("status-label");

            recentTripsContainer.getChildren()
                    .add(errorLabel);

            e.printStackTrace();
        }
    }
}
