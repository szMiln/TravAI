
package hu.travai.controller;

import hu.travai.model.*;
import hu.travai.service.AdminService;


import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.time.LocalTime;
import java.sql.SQLException;

public class AdminController {

    @FXML private TabPane adminTabs;
    @FXML private Label statusLabel;

    private AdminService adminService;

    private final ListView<User> userList =
            new ListView<>();

    private final ListView<Destination> destinationList =
            new ListView<>();

    private final ListView<Attraction> attractionList =
            new ListView<>();

    private final ComboBox<Destination> destinationBox =
            new ComboBox<>();

    private final ComboBox<AttractionCategory> categoryBox =
            new ComboBox<>();

    public void initializeModule(
            AdminService adminService
    ) {

        this.adminService = adminService;

        adminTabs.getTabs().setAll(
                createUsersTab(),
                createDestinationsTab(),
                createAttractionsTab()
        );

        refreshData();
    }

    private Tab createUsersTab() {

        userList.setPrefHeight(300);

        userList.getStyleClass().add("planner-list");

        userList.setCellFactory(list -> new ListCell<>() {

            @Override
            protected void updateItem(
                    User user,
                    boolean empty
            ) {

                super.updateItem(user, empty);

                setText(empty || user == null
                        ? null
                        : user.getUsername()
                        + " | " + user.getEmail()
                        + " | " + user.getRole()
                        + " | "
                        + (user.isActive()
                        ? "Active" : "Inactive"));
            }
        });

        ComboBox<Role> roleBox = new ComboBox<>();

        roleBox.getItems().setAll(Role.values());

        CheckBox activeBox =
                new CheckBox("Active account");

        activeBox.getStyleClass()
                .add("planner-check-box");

        userList.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldUser, user) -> {

                    if (user != null) {
                        roleBox.setValue(user.getRole());
                        activeBox.setSelected(user.isActive());
                    }
                });

        Button save = primaryButton("Save user settings");

        save.setOnAction(event -> {

            User user = userList.getSelectionModel()
                    .getSelectedItem();

            if (user == null) {
                showStatus("Select a user first.", false);
                return;
            }

            try {

                boolean updated =
                        adminService.updateUserAccess(
                                user.getId(),
                                roleBox.getValue(),
                                activeBox.isSelected()
                        );

                refreshUsers();

                showStatus(
                        updated
                                ? "User updated."
                                : "User not found.",
                        updated
                );

            } catch (Exception e) {
                showStatus(e.getMessage(), false);
            }
        });

        VBox content = container(
                heading("User management"),
                userList,
                fieldLabel("Account role"),
                roleBox,
                activeBox,
                save
        );

        return tab("Users", content);
    }

    private Tab createDestinationsTab() {

        destinationList.setPrefHeight(240);

        destinationList.getStyleClass()
                .add("planner-list");

        TextField name = new TextField();
        name.setPromptText("e.g. Prague");

        TextField country = new TextField();
        country.setPromptText("e.g. Czech Republic");

        Button add = primaryButton("Add destination");

        add.setOnAction(event -> {

            try {

                adminService.addDestination(
                        name.getText(),
                        country.getText()
                );

                name.clear();
                country.clear();

                refreshDestinations();

                showStatus("Destination added.", true);

            } catch (Exception e) {
                showStatus(e.getMessage(), false);
            }
        });

        VBox content = container(
                heading("Destination management"),
                destinationList,
                heading("Add destination"),
                fieldLabel("City name"),
                name,
                fieldLabel("Country"),
                country,
                add
        );

        return tab("Destinations", content);
    }

    private Tab createAttractionsTab() {

        destinationBox.setMaxWidth(Double.MAX_VALUE);
        categoryBox.setMaxWidth(Double.MAX_VALUE);

        destinationBox.setPromptText("Select destination");
        categoryBox.setPromptText("Select category");

        destinationBox.setOnAction(
                event -> refreshAttractions()
        );

        attractionList.setPrefHeight(230);

        attractionList.getStyleClass()
                .add("planner-list");

        attractionList.setCellFactory(list ->
                new ListCell<>() {

                    @Override
                    protected void updateItem(
                            Attraction attraction,
                            boolean empty
                    ) {

                        super.updateItem(attraction, empty);

                        setText(
                                empty || attraction == null
                                        ? null
                                        : attraction.name()
                                        + " | "
                                        + attraction.category().name()
                                        + " | "
                                        + attraction.price()
                                        + " Ft | "
                                        + attraction.durationMinutes()
                                        + " min"
                        );
                    }
                });

        TextField name = new TextField();

        TextField price = new TextField("0");

        TextField duration = new TextField("60");

        TextField opening = new TextField("09:00");

        TextField closing = new TextField("17:00");

        Button add = primaryButton("Add attraction");

        add.setOnAction(event -> {

            try {

                adminService.addAttraction(
                        destinationBox.getValue(),
                        categoryBox.getValue(),
                        name.getText(),
                        Long.parseLong(price.getText().trim()),
                        Integer.parseInt(duration.getText().trim()),
                        LocalTime.parse(opening.getText().trim()),
                        LocalTime.parse(closing.getText().trim())
                );

                name.clear();

                refreshAttractions();

                showStatus("Attraction added.", true);

            } catch (Exception e) {
                showStatus(e.getMessage(), false);
            }
        });

        VBox content = container(
                heading("Attraction management"),
                fieldLabel("Destination"),
                destinationBox,
                attractionList,
                heading("Add attraction"),
                fieldLabel("Category"),
                categoryBox,
                fieldLabel("Attraction name"),
                name,
                fieldLabel("Price per person (HUF)"),
                price,
                fieldLabel("Duration (minutes)"),
                duration,
                fieldLabel("Opening time (HH:mm)"),
                opening,
                fieldLabel("Closing time (HH:mm)"),
                closing,
                add
        );

        return tab("Attractions", content);
    }

    private void refreshData() {

        try {

            refreshUsers();
            refreshDestinations();

            categoryBox.getItems().setAll(
                    adminService.getCategories()
            );

        } catch (Exception e) {
            showStatus(e.getMessage(), false);
        }
    }

    private void refreshUsers() throws SQLException {

        userList.getItems().setAll(
                adminService.getUsers()
        );
    }

    private void refreshDestinations()
            throws SQLException {

        var destinations =
                adminService.getDestinations();

        destinationList.getItems().setAll(destinations);
        destinationBox.getItems().setAll(destinations);

        destinationBox.getSelectionModel()
                .selectFirst();

        refreshAttractions();
    }

    private void refreshAttractions() {

        Destination destination =
                destinationBox.getValue();

        attractionList.getItems().clear();

        if (destination == null) {
            return;
        }

        try {

            attractionList.getItems().setAll(
                    adminService.getAttractions(
                            destination.getId()
                    )
            );

        } catch (Exception e) {
            showStatus(e.getMessage(), false);
        }
    }

    private VBox container(javafx.scene.Node... nodes) {

        VBox box = new VBox(14, nodes);

        box.setPadding(new Insets(25));

        box.getStyleClass().add("stat-card");

        return box;
    }

    private Tab tab(String name, VBox content) {

        Tab tab = new Tab(name, content);

        tab.setClosable(false);

        return tab;
    }

    private Label heading(String text) {

        Label label = new Label(text);

        label.getStyleClass().add("section-title");

        return label;
    }

    private Label fieldLabel(String text) {

        Label label = new Label(text);

        label.getStyleClass().add("field-label");

        return label;
    }

    private Button primaryButton(String text) {

        Button button = new Button(text);

        button.getStyleClass().add("primary-button");

        return button;
    }

    private void showStatus(
            String message,
            boolean success
    ) {

        statusLabel.setText(message);

        statusLabel.setStyle(
                success
                        ? "-fx-text-fill: #4ade80;"
                        : "-fx-text-fill: #f87171;"
        );
    }
}
