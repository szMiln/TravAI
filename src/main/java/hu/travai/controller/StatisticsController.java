
package hu.travai.controller;

import hu.travai.model.*;
import hu.travai.service.BudgetService;
import hu.travai.service.TravelPlanService;

import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.*;

public class StatisticsController {

    @FXML private ComboBox<TravelPlan> planBox;

    @FXML private Label budgetLabel;
    @FXML private Label totalCostLabel;
    @FXML private Label remainingLabel;
    @FXML private Label usageLabel;
    @FXML private Label statusLabel;

    @FXML private PieChart costChart;
    @FXML private PieChart budgetChart;

    @FXML private BarChart<String, Number> expenseChart;

    private TravelPlanService travelPlanService;

    private final BudgetService budgetService =
            new BudgetService();

    public void initializeModule(
            TravelPlanService travelPlanService
    ) {

        this.travelPlanService = travelPlanService;

        costChart.setAnimated(false);
        budgetChart.setAnimated(false);
        expenseChart.setAnimated(false);

        try {

            planBox.getItems().setAll(
                    travelPlanService.getAllPlans()
            );

            if (planBox.getItems().isEmpty()) {

                statusLabel.setText(
                        "Save a travel plan first."
                );

                return;
            }

            planBox.getSelectionModel().selectFirst();

            handlePlanChanged();

        } catch (SQLException e) {

            statusLabel.setText(
                    "Unable to load statistics."
            );

            e.printStackTrace();
        }
    }

    @FXML
    private void handlePlanChanged() {

        TravelPlan plan = planBox.getValue();

        costChart.getData().clear();
        budgetChart.getData().clear();
        expenseChart.getData().clear();

        if (plan == null) {

            budgetLabel.setText("-");
            totalCostLabel.setText("-");
            remainingLabel.setText("-");
            usageLabel.setText("-");

            return;
        }

        BigDecimal budget =
                plan.getTrip().getBudget();

        BigDecimal totalCost =
                budgetService.calculateTotalCost(plan);

        BigDecimal remaining =
                budget.subtract(totalCost);

        BigDecimal usage =
                budgetService.calculateBudgetUsage(plan);

        budgetLabel.setText(money(budget));

        totalCostLabel.setText(money(totalCost));

        remainingLabel.setText(money(remaining));

        usageLabel.setText(
                usage.toPlainString() + "%"
        );

        remainingLabel.setStyle(
                remaining.signum() < 0
                        ? "-fx-text-fill: #f87171;"
                        : "-fx-text-fill: #4ade80;"
        );

        usageLabel.setStyle(
                usage.compareTo(
                        BigDecimal.valueOf(100)
                ) > 0
                        ? "-fx-text-fill: #f87171;"
                        : "-fx-text-fill: #60a5fa;"
        );

        updateCostChart(plan);

        updateBudgetChart(
                budget,
                totalCost
        );

        updateExpenseChart(plan);

        statusLabel.setText(
                "Statistics updated successfully."
        );

        statusLabel.setStyle(
                "-fx-text-fill: #4ade80;"
        );
    }

    private void updateCostChart(
            TravelPlan plan
    ) {

        addPieData(
                costChart,
                "Accommodation",
                budgetService
                        .calculateAccommodationCost(plan)
        );

        addPieData(
                costChart,
                "Transport",
                budgetService
                        .calculateTransportCost(plan)
        );

        addPieData(
                costChart,
                "Activities",
                budgetService
                        .calculateActivityCost(plan)
        );

        addPieData(
                costChart,
                "Additional expenses",
                budgetService
                        .calculateAdditionalExpenses(plan)
        );
    }

    private void updateBudgetChart(
            BigDecimal budget,
            BigDecimal totalCost
    ) {

        BigDecimal used =
                totalCost.min(budget);

        BigDecimal remaining =
                budget.subtract(totalCost)
                        .max(BigDecimal.ZERO);

        BigDecimal exceeded =
                totalCost.subtract(budget)
                        .max(BigDecimal.ZERO);

        addPieData(
                budgetChart,
                "Used budget",
                used
        );

        addPieData(
                budgetChart,
                "Remaining",
                remaining
        );

        addPieData(
                budgetChart,
                "Exceeded budget",
                exceeded
        );
    }

    private void updateExpenseChart(
            TravelPlan plan
    ) {

        Map<String, BigDecimal> estimated =
                new TreeMap<>();

        Map<String, BigDecimal> actual =
                new TreeMap<>();

        for (Expense expense : plan.getExpenses()) {

            // Compare only expenses with known actual values.

            if (expense.actualAmount() == null) {
                continue;
            }

            String category =
                    expense.category().name();

            estimated.merge(
                    category,
                    expense.estimatedAmount(),
                    BigDecimal::add
            );

            actual.merge(
                    category,
                    expense.actualAmount(),
                    BigDecimal::add
            );
        }

        XYChart.Series<String, Number>
                estimatedSeries =
                new XYChart.Series<>();

        estimatedSeries.setName("Estimated");

        XYChart.Series<String, Number>
                actualSeries =
                new XYChart.Series<>();

        actualSeries.setName("Actual");

        for (String category :
                estimated.keySet()) {

            estimatedSeries.getData().add(
                    new XYChart.Data<>(
                            category,
                            estimated.get(category)
                    )
            );

            actualSeries.getData().add(
                    new XYChart.Data<>(
                            category,
                            actual.get(category)
                    )
            );
        }

        expenseChart.getData().add(estimatedSeries);
        expenseChart.getData().add(actualSeries);
    }

    private void addPieData(
            PieChart chart,
            String name,
            BigDecimal amount
    ) {

        if (amount.signum() > 0) {

            chart.getData().add(
                    new PieChart.Data(
                            name,
                            amount.doubleValue()
                    )
            );
        }
    }

    private String money(BigDecimal amount) {

        return NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("hu-HU")
        ).format(amount) + " Ft";
    }
}
