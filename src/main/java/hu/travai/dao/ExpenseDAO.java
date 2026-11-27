
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.Expense;
import hu.travai.model.ExpenseCategory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExpenseDAO {

    private final DatabaseManager databaseManager;

    public ExpenseDAO(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<ExpenseCategory> findCategories()
            throws SQLException {

        List<ExpenseCategory> categories = new ArrayList<>();

        String sql = """
                SELECT id, name
                FROM expense_categories
                ORDER BY name
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql);
                ResultSet result =
                        statement.executeQuery()
        ) {

            while (result.next()) {

                categories.add(new ExpenseCategory(
                        result.getLong("id"),
                        result.getString("name")
                ));
            }
        }

        return categories;
    }

    public boolean insert(
            Expense expense,
            long userId
    ) throws SQLException {

        String sql = """
                INSERT INTO expenses
                (travel_plan_id, category_id,
                 description, estimated_amount, actual_amount)
                SELECT p.id, ?, ?, ?, ?
                FROM travel_plans p
                JOIN trips t ON p.trip_id = t.id
                WHERE p.id = ?
                  AND t.user_id = ?
                """;

        try (Connection connection =
                     databaseManager.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setLong(
                        1, expense.category().id()
                );

                statement.setString(
                        2, expense.description()
                );

                statement.setLong(
                        3,
                        expense.estimatedAmount().longValueExact()
                );

                if (expense.actualAmount() == null) {
                    statement.setNull(4, Types.INTEGER);
                } else {
                    statement.setLong(
                            4,
                            expense.actualAmount().longValueExact()
                    );
                }

                statement.setLong(
                        5, expense.travelPlanId()
                );

                statement.setLong(6, userId);

                boolean inserted =
                        statement.executeUpdate() == 1;

                if (inserted) {
                    refreshPlanCost(
                            connection,
                            expense.travelPlanId()
                    );
                }

                connection.commit();

                return inserted;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;

            } finally {

                connection.setAutoCommit(true);
            }
        }
    }

    public boolean delete(
            long expenseId,
            long userId
    ) throws SQLException {

        String findSql = """
                SELECT e.travel_plan_id
                FROM expenses e
                JOIN travel_plans p
                    ON e.travel_plan_id = p.id
                JOIN trips t
                    ON p.trip_id = t.id
                WHERE e.id = ?
                  AND t.user_id = ?
                """;

        try (Connection connection =
                     databaseManager.getConnection()) {

            connection.setAutoCommit(false);

            try {

                long planId;

                try (PreparedStatement statement =
                             connection.prepareStatement(findSql)) {

                    statement.setLong(1, expenseId);
                    statement.setLong(2, userId);

                    try (ResultSet result =
                                 statement.executeQuery()) {

                        if (!result.next()) {

                            connection.rollback();
                            return false;
                        }

                        planId = result.getLong(
                                "travel_plan_id"
                        );
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     "DELETE FROM expenses WHERE id = ?"
                             )) {

                    statement.setLong(1, expenseId);
                    statement.executeUpdate();
                }

                refreshPlanCost(connection, planId);

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;

            } finally {

                connection.setAutoCommit(true);
            }
        }
    }

    public boolean updateActualAmount(
            long expenseId,
            Long amount,
            long userId
    ) throws SQLException {

        if (amount != null && amount < 0) {

            throw new IllegalArgumentException(
                    "Actual amount cannot be negative."
            );
        }

        String sql = """
                UPDATE expenses
                SET actual_amount = ?
                WHERE id = ?
                  AND travel_plan_id IN (
                      SELECT p.id
                      FROM travel_plans p
                      JOIN trips t ON p.trip_id = t.id
                      WHERE t.user_id = ?
                  )
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            if (amount == null) {
                statement.setNull(1, Types.INTEGER);
            } else {
                statement.setLong(1, amount);
            }

            statement.setLong(2, expenseId);
            statement.setLong(3, userId);

            return statement.executeUpdate() == 1;
        }
    }

    private void refreshPlanCost(
            Connection connection,
            long planId
    ) throws SQLException {

        String sql = """
                UPDATE travel_plans
                SET total_cost =

                    COALESCE((
                        SELECT a.price_per_night *
                            CAST(
                                julianday(t.end_date) -
                                julianday(t.start_date)
                                AS INTEGER
                            )
                        FROM accommodations a
                        JOIN trips t
                            ON t.id = travel_plans.trip_id
                        WHERE a.id =
                            travel_plans.accommodation_id
                    ), 0)

                    + COALESCE((
                        SELECT SUM(
                            o.price * t.traveler_count
                        )
                        FROM plan_transport_options pto
                        JOIN transport_options o
                            ON pto.transport_option_id = o.id
                        JOIN trips t
                            ON t.id = travel_plans.trip_id
                        WHERE pto.travel_plan_id =
                            travel_plans.id
                    ), 0)

                    + COALESCE((
                        SELECT SUM(i.cost)
                        FROM itinerary_items i
                        JOIN itinerary_days d
                            ON i.itinerary_day_id = d.id
                        WHERE d.travel_plan_id =
                            travel_plans.id
                    ), 0)

                    + COALESCE((
                        SELECT SUM(e.estimated_amount)
                        FROM expenses e
                        WHERE e.travel_plan_id =
                            travel_plans.id
                    ), 0),

                    valid = 0

                WHERE id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, planId);
            statement.executeUpdate();
        }
    }
}
