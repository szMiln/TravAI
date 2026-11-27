
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.*;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

public class TravelPlanDAO {

    private final DatabaseManager databaseManager;
    private final TravelDataDAO travelDataDAO;

    public TravelPlanDAO(DatabaseManager databaseManager) {

        this.databaseManager = databaseManager;
        this.travelDataDAO = new TravelDataDAO(databaseManager);
    }

    // ========================================
    // SAVE TRAVEL PLAN
    // ========================================

    public long save(
            TravelPlan plan,
            long userId
    ) throws SQLException {

        long planId;

        try (Connection connection =
                     databaseManager.getConnection()) {

            connection.setAutoCommit(false);

            try {

                requireOwnership(
                        connection,
                        plan.getTrip().getId(),
                        userId
                );

                planId = insertPlan(connection, plan);

                insertTransportOptions(
                        connection, planId, plan
                );

                insertDays(
                        connection, planId, plan
                );

                insertExpenses(
                        connection, planId, plan
                );

                connection.commit();

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;

            } finally {

                connection.setAutoCommit(true);
            }
        }

        plan.setId(planId);

        return planId;
    }

    private long insertPlan(
            Connection connection,
            TravelPlan plan
    ) throws SQLException {

        String sql = """
                INSERT INTO travel_plans
                (trip_id, accommodation_id,
                 profile_type, total_cost, score, valid)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            statement.setLong(
                    1, plan.getTrip().getId()
            );

            if (plan.getAccommodation() == null) {

                statement.setNull(
                        2, Types.INTEGER
                );

            } else {

                statement.setLong(
                        2,
                        plan.getAccommodation().id()
                );
            }

            statement.setString(
                    3, plan.getProfileType().name()
            );

            statement.setLong(
                    4, plan.getTotalCost().longValueExact()
            );

            statement.setDouble(
                    5, plan.getScore()
            );

            statement.setInt(
                    6, plan.isValid() ? 1 : 0
            );

            statement.executeUpdate();

            return getGeneratedId(statement);
        }
    }

    private void insertTransportOptions(
            Connection connection,
            long planId,
            TravelPlan plan
    ) throws SQLException {

        String sql = """
                INSERT INTO plan_transport_options
                (travel_plan_id, transport_option_id)
                VALUES (?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (TransportOption option :
                    plan.getTransportOptions()) {

                statement.setLong(1, planId);
                statement.setLong(2, option.id());

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private void insertDays(
            Connection connection,
            long planId,
            TravelPlan plan
    ) throws SQLException {

        String sql = """
                INSERT INTO itinerary_days
                (travel_plan_id, date, available_minutes)
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            for (ItineraryDay day : plan.getDays()) {

                statement.setLong(1, planId);

                statement.setString(
                        2, day.getDate().toString()
                );

                statement.setInt(
                        3, day.getAvailableMinutes()
                );

                statement.executeUpdate();

                long dayId = getGeneratedId(statement);

                insertItems(
                        connection, dayId, day
                );
            }
        }
    }

    private void insertItems(
            Connection connection,
            long dayId,
            ItineraryDay day
    ) throws SQLException {

        String sql = """
                INSERT INTO itinerary_items
                (itinerary_day_id, attraction_id,
                 name, start_time, end_time, cost)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (ItineraryItem item : day.getItems()) {

                statement.setLong(1, dayId);

                if (item.attraction() == null) {

                    statement.setNull(
                            2, Types.INTEGER
                    );

                } else {

                    statement.setLong(
                            2, item.attraction().id()
                    );
                }

                statement.setString(
                        3, item.name()
                );

                statement.setString(
                        4, item.startTime().toString()
                );

                statement.setString(
                        5, item.endTime().toString()
                );

                statement.setLong(
                        6, item.cost().longValueExact()
                );

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private void insertExpenses(
            Connection connection,
            long planId,
            TravelPlan plan
    ) throws SQLException {

        String sql = """
                INSERT INTO expenses
                (travel_plan_id, category_id,
                 description, estimated_amount,
                 actual_amount)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (Expense expense : plan.getExpenses()) {

                statement.setLong(1, planId);

                statement.setLong(
                        2, expense.category().id()
                );

                statement.setString(
                        3, expense.description()
                );

                statement.setLong(
                        4,
                        expense.estimatedAmount()
                                .longValueExact()
                );

                if (expense.actualAmount() == null) {

                    statement.setNull(
                            5, Types.INTEGER
                    );

                } else {

                    statement.setLong(
                            5,
                            expense.actualAmount()
                                    .longValueExact()
                    );
                }

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    // ========================================
    // LOAD SAVED PLANS
    // ========================================

    public List<TravelPlan> findByTrip(
            Trip trip,
            long userId
    ) throws SQLException {

        String sql = """
                SELECT p.*
                FROM travel_plans p
                JOIN trips t ON p.trip_id = t.id
                WHERE p.trip_id = ?
                  AND t.user_id = ?
                ORDER BY p.id DESC
                """;

        List<TravelPlan> plans = new ArrayList<>();

        long destinationId =
                trip.getDestination().getId();

        Map<Long, Attraction> attractions =
                new HashMap<>();

        for (Attraction attraction :
                travelDataDAO.findAttractions(
                        destinationId
                )) {

            attractions.put(
                    attraction.id(), attraction
            );
        }

        Map<Long, Accommodation> accommodations =
                new HashMap<>();

        for (Accommodation accommodation :
                travelDataDAO.findAccommodations(
                        destinationId
                )) {

            accommodations.put(
                    accommodation.id(), accommodation
            );
        }

        Map<Long, TransportOption> transports =
                new HashMap<>();

        for (TransportOption option :
                travelDataDAO.findTransportOptions(
                        destinationId
                )) {

            transports.put(option.id(), option);
        }

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, trip.getId());
            statement.setLong(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    long planId =
                            result.getLong("id");

                    TravelPlan plan = new TravelPlan(
                            planId,
                            trip,
                            ProfileType.valueOf(
                                    result.getString(
                                            "profile_type"
                                    )
                            )
                    );

                    long accommodationId =
                            result.getLong(
                                    "accommodation_id"
                            );

                    if (!result.wasNull()) {

                        Accommodation accommodation =
                                accommodations.get(
                                        accommodationId
                                );

                        if (accommodation == null) {

                            throw new SQLException(
                                    "Saved accommodation not found."
                            );
                        }

                        plan.setAccommodation(
                                accommodation
                        );
                    }

                    loadTransportOptions(
                            connection,
                            plan,
                            transports
                    );

                    loadDays(
                            connection,
                            plan,
                            attractions
                    );

                    loadExpenses(
                            connection,
                            plan
                    );

                    plan.setTotalCost(
                            BigDecimal.valueOf(
                                    result.getLong(
                                            "total_cost"
                                    )
                            )
                    );

                    plan.setScore(
                            result.getDouble("score")
                    );

                    plan.setValid(
                            result.getInt("valid") == 1
                    );

                    plans.add(plan);
                }
            }
        }

        return plans;
    }

    private void loadTransportOptions(
            Connection connection,
            TravelPlan plan,
            Map<Long, TransportOption> transports
    ) throws SQLException {

        String sql = """
                SELECT transport_option_id
                FROM plan_transport_options
                WHERE travel_plan_id = ?
                ORDER BY transport_option_id
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, plan.getId());

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    TransportOption option =
                            transports.get(
                                    result.getLong(
                                            "transport_option_id"
                                    )
                            );

                    if (option == null) {

                        throw new SQLException(
                                "Saved transport option not found."
                        );
                    }

                    plan.addTransportOption(option);
                }
            }
        }
    }

    private void loadDays(
            Connection connection,
            TravelPlan plan,
            Map<Long, Attraction> attractions
    ) throws SQLException {

        String sql = """
                SELECT *
                FROM itinerary_days
                WHERE travel_plan_id = ?
                ORDER BY date
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, plan.getId());

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    ItineraryDay day =
                            new ItineraryDay(
                                    result.getLong("id"),
                                    LocalDate.parse(
                                            result.getString("date")
                                    ),
                                    result.getInt(
                                            "available_minutes"
                                    )
                            );

                    loadItems(
                            connection,
                            day,
                            attractions
                    );

                    plan.addDay(day);
                }
            }
        }
    }

    private void loadItems(
            Connection connection,
            ItineraryDay day,
            Map<Long, Attraction> attractions
    ) throws SQLException {

        String sql = """
                SELECT *
                FROM itinerary_items
                WHERE itinerary_day_id = ?
                ORDER BY start_time
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, day.getId());

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    Attraction attraction = null;

                    long attractionId =
                            result.getLong(
                                    "attraction_id"
                            );

                    if (!result.wasNull()) {

                        attraction = attractions.get(
                                attractionId
                        );

                        if (attraction == null) {

                            throw new SQLException(
                                    "Saved attraction not found."
                            );
                        }
                    }

                    day.addItem(
                            new ItineraryItem(
                                    result.getLong("id"),
                                    attraction,
                                    result.getString("name"),
                                    LocalTime.parse(
                                            result.getString(
                                                    "start_time"
                                            )
                                    ),
                                    LocalTime.parse(
                                            result.getString(
                                                    "end_time"
                                            )
                                    ),
                                    BigDecimal.valueOf(
                                            result.getLong("cost")
                                    )
                            )
                    );
                }
            }
        }
    }

    private void loadExpenses(
            Connection connection,
            TravelPlan plan
    ) throws SQLException {

        String sql = """
                SELECT e.*,
                       c.name AS category_name
                FROM expenses e
                JOIN expense_categories c
                    ON e.category_id = c.id
                WHERE e.travel_plan_id = ?
                ORDER BY e.id
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, plan.getId());

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    long actual =
                            result.getLong("actual_amount");

                    BigDecimal actualAmount =
                            result.wasNull()
                                    ? null
                                    : BigDecimal.valueOf(actual);

                    ExpenseCategory category =
                            new ExpenseCategory(
                                    result.getLong("category_id"),
                                    result.getString("category_name")
                            );

                    plan.addExpense(
                            new Expense(
                                    result.getLong("id"),
                                    plan.getId(),
                                    category,
                                    result.getString("description"),
                                    BigDecimal.valueOf(
                                            result.getLong(
                                                    "estimated_amount"
                                            )
                                    ),
                                    actualAmount
                            )
                    );
                }
            }
        }
    }

    // ========================================
    // DELETE AND COUNT
    // ========================================

    public boolean delete(
            long planId,
            long userId
    ) throws SQLException {

        String sql = """
                DELETE FROM travel_plans
                WHERE id = ?
                  AND trip_id IN (
                      SELECT id
                      FROM trips
                      WHERE user_id = ?
                  )
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, planId);
            statement.setLong(2, userId);

            return statement.executeUpdate() == 1;
        }
    }

    public int countByUser(
            long userId
    ) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM travel_plans p
                JOIN trips t ON p.trip_id = t.id
                WHERE t.user_id = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                return result.next()
                        ? result.getInt(1)
                        : 0;
            }
        }
    }

    // ========================================
    // HELPER METHODS
    // ========================================

    private void requireOwnership(
            Connection connection,
            long tripId,
            long userId
    ) throws SQLException {

        String sql = """
                SELECT id
                FROM trips
                WHERE id = ?
                  AND user_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, tripId);
            statement.setLong(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                if (!result.next()) {

                    throw new SecurityException(
                            "Trip access denied."
                    );
                }
            }
        }
    }

    private long getGeneratedId(
            PreparedStatement statement
    ) throws SQLException {

        try (ResultSet keys =
                     statement.getGeneratedKeys()) {

            if (keys.next()) {
                return keys.getLong(1);
            }

            throw new SQLException(
                    "Unable to retrieve generated ID."
            );
        }
    }

    public boolean updateValidation(
            TravelPlan plan,
            long userId
    ) throws SQLException {

        String sql = """
            UPDATE travel_plans
            SET total_cost = ?,
                score = ?,
                valid = ?
            WHERE id = ?
              AND trip_id IN (
                  SELECT id FROM trips
                  WHERE user_id = ?
              )
            """;

        try (
                Connection connection =
                        databaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(
                    1,
                    plan.getTotalCost().longValueExact()
            );

            statement.setDouble(2, plan.getScore());

            statement.setInt(
                    3, plan.isValid() ? 1 : 0
            );

            statement.setLong(4, plan.getId());
            statement.setLong(5, userId);

            return statement.executeUpdate() == 1;
        }
    }


    public void removeItineraryItem(
            long itemId,
            TravelPlan plan,
            long userId
    ) throws SQLException {

        String deleteSql = """
            DELETE FROM itinerary_items
            WHERE id = ?
              AND itinerary_day_id IN (
                  SELECT d.id
                  FROM itinerary_days d
                  JOIN travel_plans p
                      ON d.travel_plan_id = p.id
                  JOIN trips t ON p.trip_id = t.id
                  WHERE p.id = ?
                    AND t.user_id = ?
              )
            """;

        String updateSql = """
            UPDATE travel_plans
            SET total_cost = ?,
                score = ?,
                valid = ?
            WHERE id = ?
              AND trip_id IN (
                  SELECT id FROM trips
                  WHERE user_id = ?
              )
            """;

        try (Connection connection =
                     databaseManager.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteSql)) {

                    statement.setLong(1, itemId);
                    statement.setLong(2, plan.getId());
                    statement.setLong(3, userId);

                    if (statement.executeUpdate() != 1) {

                        throw new SQLException(
                                "Itinerary item not found."
                        );
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(updateSql)) {

                    statement.setLong(
                            1,
                            plan.getTotalCost().longValueExact()
                    );

                    statement.setDouble(2, plan.getScore());

                    statement.setInt(
                            3, plan.isValid() ? 1 : 0
                    );

                    statement.setLong(4, plan.getId());
                    statement.setLong(5, userId);

                    if (statement.executeUpdate() != 1) {

                        throw new SQLException(
                                "Unable to update travel plan."
                        );
                    }
                }

                connection.commit();

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;

            } finally {

                connection.setAutoCommit(true);
            }
        }
    }


}
