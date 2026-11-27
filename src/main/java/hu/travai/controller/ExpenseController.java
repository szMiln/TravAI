
package hu.travai.controller;

import hu.travai.model.*;
import hu.travai.service.*;
import hu.travai.util.DialogUtil;

import javafx.fxml.FXML;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.Locale;

public class ExpenseController {

    @FXML private ComboBox<TravelPlan> planBox;
    @FXML private ComboBox<ExpenseCategory> categoryBox;

    @FXML private TextField descriptionField;
    @FXML private TextField estimatedField;
    @FXML private TextField actualField;

    @FXML private Label budgetLabel;
    @FXML private Label estimatedLabel;
    @FXML private Label remainingLabel;
    @FXML private Label actualTotalLabel;
    @FXML private Label projectedTotalLabel;
    @FXML private Label statusLabel;

    @FXML private Button addButton;

    @FXML private TableView<Expense> expenseTable;

    @FXML private TableColumn<Expense, String>
            descriptionColumn;

    @FXML private TableColumn<Expense, String>
            categoryColumn;

    @FXML private TableColumn<Expense, String>
            estimatedColumn;

    @FXML private TableColumn<Expense, String>
            actualColumn;

    private TravelPlanService travelPlanService;
    private ExpenseService expenseService;

    private final BudgetService budgetService =
            new BudgetService();

    @FXML
    private void initialize() {

        descriptionColumn.setCellValueFactory(
                data -> new SimpleStringProperty(
                        data.getValue().description()
                )
        );

        categoryColumn.setCellValueFactory(
                data -> new SimpleStringProperty(
                        data.getValue().category().name()
                )
        );

        estimatedColumn.setCellValueFactory(
                data -> new SimpleStringProperty(
                        money(data.getValue().estimatedAmount())
                )
        );

        actualColumn.setCellValueFactory(
                data -> new SimpleStringProperty(
                        data.getValue().actualAmount() == null
                                ? "-"
                                : money(
                                data.getValue().actualAmount()
                        )
                )
        );

        expenseTable.setPlaceholder(
                new Label("No recorded expenses")
        );

        addButton.setDisable(true);
    }

    public void initializeModule(
            TravelPlanService travelPlanService,
            ExpenseService expenseService
    ) {

        this.travelPlanService = travelPlanService;
        this.expenseService = expenseService;

        try {

            categoryBox.getItems().setAll(
                    expenseService.getCategories()
            );

            refreshPlans(0);

        } catch (SQLException e) {

            showStatus("Unable to load expenses.", false);

            e.printStackTrace();
        }
    }

    private void refreshPlans(long selectedId)
            throws SQLException {

        planBox.getItems().setAll(
                travelPlanService.getAllPlans()
        );

        if (planBox.getItems().isEmpty()) {

            addButton.setDisable(true);

            expenseTable.getItems().clear();

            showStatus(
                    "Save a travel plan first.",
                    false
            );

            return;
        }

        TravelPlan selected = planBox.getItems().stream()

                .filter(plan ->
                        plan.getId() == selectedId)

                .findFirst()

                .orElse(
                        planBox.getItems().getFirst()
                );

        planBox.setValue(selected);

        handlePlanChanged();
    }

    @FXML
    private void handlePlanChanged() {

        TravelPlan plan = planBox.getValue();

        addButton.setDisable(plan == null);

        expenseTable.getItems().clear();

        if (plan == null) {
            return;
        }

        expenseTable.getItems().setAll(
                plan.getExpenses()
        );

        BigDecimal estimated =
                budgetService.calculateTotalCost(plan);

        BigDecimal actual =
                budgetService
                        .calculateTrackedActualExpenses(plan);

        BigDecimal projected = estimated;

        for (Expense expense : plan.getExpenses()) {

            projected = projected

                    .subtract(expense.estimatedAmount())

                    .add(expense.getEffectiveAmount());
        }

        budgetLabel.setText(
                money(plan.getTrip().getBudget())
        );

        estimatedLabel.setText(
                money(estimated)
        );

        remainingLabel.setText(
                money(
                        plan.getTrip().getBudget()
                                .subtract(estimated)
                )
        );

        actualTotalLabel.setText(
                money(actual)
        );

        projectedTotalLabel.setText(
                money(projected)
        );

        remainingLabel.setStyle(
                estimated.compareTo(
                        plan.getTrip().getBudget()
                ) > 0
                        ? "-fx-text-fill: #f87171;"
                        : "-fx-text-fill: #4ade80;"
        );
    }

    @FXML
    private void handleAddExpense() {

        TravelPlan plan = planBox.getValue();

        if (plan == null) {
            return;
        }

        try {

            BigDecimal estimated =
                    parseAmount(estimatedField.getText());

            BigDecimal actual =
                    actualField.getText().isBlank()
                            ? null
                            : parseAmount(actualField.getText());

            boolean success = expenseService.addExpense(
                    plan.getId(),
                    categoryBox.getValue(),
                    descriptionField.getText(),
                    estimated,
                    actual
            );

            if (!success) {

                showStatus("Unable to add expense.", false);
                return;
            }

            descriptionField.clear();
            estimatedField.clear();
            actualField.clear();

            refreshPlans(plan.getId());

            showStatus("Expense added successfully.", true);

        } catch (IllegalArgumentException e) {

            showStatus(e.getMessage(), false);

        } catch (SQLException e) {

            showStatus("Database error.", false);

            e.printStackTrace();
        }
    }

    @FXML
    private void handleUpdateActual() {

        TravelPlan plan = planBox.getValue();

        Expense expense =
                expenseTable.getSelectionModel()
                        .getSelectedItem();

        if (plan == null || expense == null) {

            showStatus(
                    "Select an expense first.",
                    false
            );

            return;
        }

        TextInputDialog dialog = new TextInputDialog(
                expense.actualAmount() == null
                        ? ""
                        : expense.actualAmount().toPlainString()
        );

        dialog.setTitle("Update actual expense");

        dialog.setHeaderText(expense.description());

        dialog.setContentText(
                "Actual amount (HUF, empty = unknown):"
        );

        DialogUtil.applyDarkTheme(dialog);

        dialog.showAndWait().ifPresent(value -> {

            try {

                BigDecimal actual =
                        value.isBlank()
                                ? null
                                : parseAmount(value);

                if (expenseService.updateActualAmount(
                        expense.id(),
                        actual
                )) {

                    refreshPlans(plan.getId());

                    showStatus("Expense updated.", true);

                } else {

                    showStatus("Unable to update expense.", false);
                }

            } catch (IllegalArgumentException e) {

                showStatus(e.getMessage(), false);

            } catch (SQLException e) {

                showStatus("Database error.", false);

                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleDeleteExpense() {

        TravelPlan plan = planBox.getValue();

        Expense expense =
                expenseTable.getSelectionModel()
                        .getSelectedItem();

        if (plan == null || expense == null) {

            showStatus("Select an expense first.", false);
            return;
        }

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete " + expense.description() + "?",
                ButtonType.YES,
                ButtonType.CANCEL
        );

        DialogUtil.applyDarkTheme(alert);

        if (alert.showAndWait()
                .orElse(ButtonType.CANCEL)
                != ButtonType.YES) {

            return;
        }

        try {

            if (expenseService.deleteExpense(expense.id())) {

                refreshPlans(plan.getId());

                showStatus("Expense deleted.", true);

            } else {

                showStatus("Unable to delete expense.", false);
            }

        } catch (SQLException e) {

            showStatus("Database error.", false);

            e.printStackTrace();
        }
    }

    private BigDecimal parseAmount(String input) {

        String value = input.replaceAll("\\s+", "");

        if (!value.matches("[0-9]+")) {

            throw new IllegalArgumentException(
                    "Enter a valid whole HUF amount."
            );
        }

        return new BigDecimal(value);
    }

    private String money(BigDecimal amount) {

        return NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("hu-HU")
        ).format(amount) + " Ft";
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
