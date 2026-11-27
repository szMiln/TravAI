
package hu.travai;

import hu.travai.config.DatabaseManager;
import hu.travai.controller.LoginController;
import hu.travai.controller.RegisterController;
import hu.travai.dao.UserDAO;
import hu.travai.service.AuthService;
import hu.travai.controller.DashboardController;
import hu.travai.dao.DestinationDAO;
import hu.travai.dao.TripDAO;
import hu.travai.service.TripService;
import hu.travai.dao.TravelDataDAO;
import hu.travai.dao.TripSettingsDAO;
import hu.travai.service.BudgetService;
import hu.travai.service.ValidationService;
import hu.travai.service.OptimizationService;
import hu.travai.service.PlanningService;
import hu.travai.service.TripSettingsService;
import hu.travai.dao.TravelPlanDAO;
import hu.travai.service.TravelPlanService;
import hu.travai.ai.OllamaClient;
import hu.travai.service.AIService;
import hu.travai.dao.ExpenseDAO;
import hu.travai.service.ExpenseService;
import hu.travai.dao.AdminDAO;
import hu.travai.service.AdminService;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Files;
import java.nio.file.Path;

public class TravAIApplication extends Application {

    private Stage primaryStage;
    private AuthService authService;
    private TripService tripService;
    private PlanningService planningService;
    private TripSettingsService tripSettingsService;
    private TravelPlanService travelPlanService;
    private AIService aiService;
    private ExpenseService expenseService;
    private AdminService adminService;

    @Override
    public void start(Stage stage) throws Exception {

        this.primaryStage = stage;

        Path databasePath = Path.of(
                System.getProperty(
                        "travai.db.path",
                        "../../data/travai.db"
                )
        ).toAbsolutePath().normalize();

        DatabaseManager databaseManager =
                new DatabaseManager(databasePath);

        if (Files.notExists(databasePath)) {
            databaseManager.initializeDatabase();
        }

        UserDAO userDAO = new UserDAO(databaseManager);

        authService = new AuthService(userDAO);
        TripDAO tripDAO = new TripDAO(databaseManager);

        DestinationDAO destinationDAO =
                new DestinationDAO(databaseManager);

        tripService = new TripService(
                tripDAO,
                destinationDAO,
                authService
        );

        TravelDataDAO travelDataDAO =
                new TravelDataDAO(databaseManager);

        TripSettingsDAO tripSettingsDAO =
                new TripSettingsDAO(databaseManager);

        BudgetService budgetService =
                new BudgetService();

        ValidationService validationService =
                new ValidationService(budgetService);

        OptimizationService optimizationService =
                new OptimizationService(
                        budgetService,
                        validationService
                );

        tripSettingsService = new TripSettingsService(
                authService,
                tripService,
                travelDataDAO,
                tripSettingsDAO
        );

        planningService = new PlanningService(
                authService,
                tripService,
                travelDataDAO,
                tripSettingsDAO,
                optimizationService
        );

        TravelPlanDAO travelPlanDAO =
                new TravelPlanDAO(databaseManager);

        travelPlanService = new TravelPlanService(
                travelPlanDAO,
                authService,
                tripService,
                tripSettingsService,
                validationService,
                optimizationService
        );

        aiService = new AIService(
                new OllamaClient()
        );

        expenseService = new ExpenseService(
                new ExpenseDAO(databaseManager),
                authService
        );

        adminService = new AdminService(
                authService,
                userDAO,
                new AdminDAO(databaseManager),
                destinationDAO,
                travelDataDAO
        );

        primaryStage.setTitle("TravAI");
        primaryStage.setMinWidth(850);
        primaryStage.setMinHeight(550);

        showLogin();

        primaryStage.show();
        primaryStage.centerOnScreen();
    }

    public void showLogin() throws Exception {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/login.fxml")
        );

        Scene scene = new Scene(loader.load(), 1000, 620);

        applyStyles(scene);

        LoginController controller = loader.getController();

        controller.setAuthService(authService);
        controller.setApplication(this);

        primaryStage.setMaximized(false);
        primaryStage.setScene(scene);
        primaryStage.setTitle("TravAI");
        primaryStage.sizeToScene();
        primaryStage.centerOnScreen();
    }

    public void showRegister() throws Exception {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/register.fxml")
        );

        Scene scene = new Scene(loader.load(), 1000, 620);

        applyStyles(scene);

        RegisterController controller = loader.getController();

        controller.setAuthService(authService);
        controller.setApplication(this);

        primaryStage.setScene(scene);
    }

    public void showDashboard() throws Exception {

        if (!authService.isLoggedIn()) {
            showLogin();
            return;
        }

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/dashboard.fxml")
        );

        Scene scene = new Scene(loader.load(), 1280, 800);

        applyStyles(scene);

        DashboardController controller =
                loader.getController();

        controller.initializeSession(authService, this);

        primaryStage.setScene(scene);
        primaryStage.setTitle("TravAI - Dashboard");
        primaryStage.setMaximized(true);
    }


    private void applyStyles(Scene scene) {

        scene.getStylesheets().add(
                getClass()
                        .getResource("/css/style.css")
                        .toExternalForm()
        );
    }

    public PlanningService getPlanningService() {
        return planningService;
    }

    public TripSettingsService getTripSettingsService() {
        return tripSettingsService;
    }

    public TravelPlanService getTravelPlanService() {
        return travelPlanService;
    }

    public AIService getAIService() {
        return aiService;
    }

    public TripService getTripService() {
        return tripService;
    }

    public ExpenseService getExpenseService() {
        return expenseService;
    }

    public AdminService getAdminService() {
        return adminService;
    }

}
