
package hu.travai.controller;

import hu.travai.model.Trip;
import hu.travai.service.TripService;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class TripController {

    @FXML
    private VBox tripList;

    @FXML
    private Label tripCountLabel;

    @FXML
    private Label statusLabel;

    private TripService tripService;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy", Locale.ENGLISH
            );

    public void initializeModule(
            TripService tripService
    ) {

        this.tripService = tripService;

        refreshTrips();
    }

    public void refreshTrips() {

        tripList.getChildren().clear();
        statusLabel.setText("");

        try {

            List<Trip> trips = tripService.getTrips();

            tripCountLabel.setText(
                    trips.size() + " trip(s)"
            );

            if (trips.isEmpty()) {

                VBox emptyCard = new VBox(12);
                emptyCard.setAlignment(Pos.CENTER);
                emptyCard.setMinHeight(180);

                emptyCard.getStyleClass().add("stat-card");

                Label title = new Label("No trips yet");

                title.getStyleClass().add("section-title");

                Label description = new Label(
                        "Create your first trip to get started."
                );

                description.getStyleClass().add("subtitle");

                Button button = new Button("+ Create new trip");

                button.getStyleClass().add("primary-button");

                button.setOnAction(event ->
                        handleNewTrip()
                );

                emptyCard.getChildren().addAll(
                        title,
                        description,
                        button
                );

                tripList.getChildren().add(emptyCard);

                return;
            }

            for (Trip trip : trips) {

                tripList.getChildren().add(
                        createTripCard(trip)
                );
            }

        } catch (SQLException e) {

            tripCountLabel.setText("Unavailable");

            statusLabel.setText(
                    "Unable to load trips."
            );

            e.printStackTrace();
        }
    }

    private Node createTripCard(Trip trip) {

        VBox card = new VBox(12);

        card.getStyleClass().add("trip-card");

        Label title = new Label(trip.getName());

        title.getStyleClass().add("section-title");
        title.setWrapText(true);

        Label destination = new Label(
                trip.getDestination().toString()
        );

        destination.getStyleClass().add("subtitle");

        Label dates = new Label(
                trip.getStartDate().format(DATE_FORMAT)
                        + " - "
                        + trip.getEndDate().format(DATE_FORMAT)
        );

        dates.getStyleClass().add("trip-detail");

        Label duration = new Label(
                trip.getDurationDays() + " days"
                        + " / "
                        + trip.getNumberOfNights() + " nights"
        );

        duration.getStyleClass().add("trip-detail");

        Label travelers = new Label(
                trip.getTravelerCount() + " traveler(s)"
        );

        travelers.getStyleClass().add("trip-detail");

        Label budget = new Label(
                formatBudget(trip.getBudget())
        );

        budget.getStyleClass().add("trip-budget");

        HBox details = new HBox(
                20, duration, travelers, budget
        );

        details.setAlignment(Pos.CENTER_LEFT);

        Button editButton = new Button("Edit");

        editButton.getStyleClass()
                .add("secondary-button");

        editButton.setOnAction(event ->
                openTripForm(trip)
        );

        Button deleteButton = new Button("Delete");

        deleteButton.getStyleClass()
                .add("danger-button");

        deleteButton.setOnAction(event ->
                deleteTrip(trip)
        );

        HBox actions = new HBox(
                10, editButton, deleteButton
        );

        card.getChildren().addAll(
                title,
                destination,
                dates,
                details,
                new Separator(),
                actions
        );

        return card;
    }

    @FXML
    private void handleNewTrip() {
        openTripForm(null);
    }

    private void openTripForm(Trip trip) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/trip-form.fxml"
                    )
            );

            Parent root = loader.load();

            TripFormController controller =
                    loader.getController();

            controller.initializeForm(
                    tripService, trip
            );

            Scene scene = new Scene(root);

            scene.getStylesheets().add(
                    getClass()
                            .getResource("/css/style.css")
                            .toExternalForm()
            );

            Stage stage = new Stage();

            stage.setTitle(
                    trip == null
                            ? "TravAI - New trip"
                            : "TravAI - Edit trip"
            );

            stage.initModality(
                    Modality.WINDOW_MODAL
            );

            stage.initOwner(
                    tripList.getScene().getWindow()
            );

            stage.setScene(scene);
            stage.setResizable(false);
            stage.showAndWait();

            if (controller.isSaved()) {
                refreshTrips();
            }

        } catch (Exception e) {

            statusLabel.setText(
                    "Unable to open trip form."
            );

            e.printStackTrace();
        }
    }

    private void deleteTrip(Trip trip) {

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.initOwner(
                tripList.getScene().getWindow()
        );

        confirmation.setTitle("Delete trip");

        confirmation.setHeaderText(
                "Delete " + trip.getName() + "?"
        );

        confirmation.setContentText(
                "This will permanently delete the trip "
                        + "and its associated travel plans. "
                        + "This action cannot be undone."
        );

        confirmation.getButtonTypes().setAll(
                ButtonType.YES,
                ButtonType.CANCEL
        );

        boolean confirmed = confirmation.showAndWait()
                .filter(button ->
                        button == ButtonType.YES)
                .isPresent();

        if (!confirmed) {
            return;
        }

        try {

            if (tripService.deleteTrip(trip.getId())) {

                refreshTrips();

            } else {

                statusLabel.setText(
                        "Unable to delete trip."
                );
            }

        } catch (SQLException e) {

            statusLabel.setText("Database error.");

            e.printStackTrace();
        }
    }

    private String formatBudget(BigDecimal budget) {

        NumberFormat formatter =
                NumberFormat.getIntegerInstance(
                        Locale.forLanguageTag("hu-HU")
                );

        return formatter.format(budget) + " Ft";
    }
}
