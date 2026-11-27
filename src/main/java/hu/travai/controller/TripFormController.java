
package hu.travai.controller;

import hu.travai.model.Destination;
import hu.travai.model.Trip;
import hu.travai.service.TripService;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

public class TripFormController {

    @FXML
    private Label formTitle;

    @FXML
    private TextField nameField;

    @FXML
    private ComboBox<Destination> destinationBox;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private DatePicker endDatePicker;

    @FXML
    private Spinner<Integer> travelerSpinner;

    @FXML
    private TextField budgetField;

    @FXML
    private Label statusLabel;

    private TripService tripService;
    private Trip editingTrip;

    private boolean saved = false;

    @FXML
    private void initialize() {

        travelerSpinner.setValueFactory(
                new SpinnerValueFactory
                        .IntegerSpinnerValueFactory(1, 100, 1)
        );

        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(
                LocalDate.now().plusDays(2)
        );
    }

    public void initializeForm(
            TripService tripService,
            Trip trip
    ) throws SQLException {

        this.tripService = tripService;
        this.editingTrip = trip;

        destinationBox.getItems().setAll(
                tripService.getDestinations()
        );

        if (trip == null) {

            formTitle.setText("Create new trip");

        } else {

            formTitle.setText("Edit trip");

            nameField.setText(trip.getName());

            destinationBox.getItems().stream()
                    .filter(destination ->
                            destination.getId()
                                    == trip.getDestination().getId())
                    .findFirst()
                    .ifPresent(destinationBox::setValue);

            startDatePicker.setValue(
                    trip.getStartDate()
            );

            endDatePicker.setValue(
                    trip.getEndDate()
            );

            travelerSpinner.getValueFactory()
                    .setValue(trip.getTravelerCount());

            budgetField.setText(
                    trip.getBudget().toPlainString()
            );
        }
    }

    @FXML
    private void handleSave() {

        try {

            String budgetText = budgetField.getText()
                    .replaceAll("\\s+", "");

            if (!budgetText.matches("[0-9]+")) {

                throw new IllegalArgumentException(
                        "Enter a valid whole HUF amount."
                );
            }

            Trip trip = new Trip();

            trip.setName(nameField.getText());
            trip.setDestination(destinationBox.getValue());

            trip.setStartDate(
                    startDatePicker.getValue()
            );

            trip.setEndDate(
                    endDatePicker.getValue()
            );

            trip.setTravelerCount(
                    travelerSpinner.getValue()
            );

            trip.setBudget(
                    new BigDecimal(budgetText)
            );

            boolean success;

            if (editingTrip == null) {

                success = tripService.createTrip(trip);

            } else {

                trip.setId(editingTrip.getId());

                success = tripService.updateTrip(trip);
            }

            if (success) {

                saved = true;
                closeWindow();

            } else {

                statusLabel.setText(
                        "Unable to save trip."
                );
            }

        } catch (IllegalArgumentException e) {

            statusLabel.setText(e.getMessage());

        } catch (SQLException e) {

            statusLabel.setText("Database error.");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {

        Stage stage = (Stage) nameField
                .getScene()
                .getWindow();

        stage.close();
    }

    public boolean isSaved() {
        return saved;
    }
}
