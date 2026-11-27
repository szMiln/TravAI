
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.AttractionCategory;
import hu.travai.model.Preference;
import hu.travai.model.TravelConstraint;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TripSettingsDAO {

    private final DatabaseManager databaseManager;

    public TripSettingsDAO(
            DatabaseManager databaseManager
    ) {
        this.databaseManager = databaseManager;
    }

    public List<Preference> findPreferences(
            long tripId,
            long userId
    ) throws SQLException {

        String sql = """
                SELECT p.id,
                       p.trip_id,
                       p.category_id,
                       p.weight,
                       c.name AS category_name
                FROM preferences p
                JOIN attraction_categories c
                    ON p.category_id = c.id
                JOIN trips t
                    ON p.trip_id = t.id
                WHERE p.trip_id = ?
                  AND t.user_id = ?
                ORDER BY c.name
                """;

        List<Preference> preferences =
                new ArrayList<>();

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, tripId);
            statement.setLong(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    AttractionCategory category =
                            new AttractionCategory(
                                    result.getLong("category_id"),
                                    result.getString("category_name")
                            );

                    preferences.add(
                            new Preference(
                                    result.getLong("id"),
                                    result.getLong("trip_id"),
                                    category,
                                    result.getDouble("weight")
                            )
                    );
                }
            }
        }

        return preferences;
    }

    public List<TravelConstraint> findConstraints(
            long tripId,
            long userId
    ) throws SQLException {

        String sql = """
                SELECT c.*
                FROM travel_constraints c
                JOIN trips t
                    ON c.trip_id = t.id
                WHERE c.trip_id = ?
                  AND t.user_id = ?
                ORDER BY c.id
                """;

        List<TravelConstraint> constraints =
                new ArrayList<>();

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, tripId);
            statement.setLong(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    constraints.add(
                            new TravelConstraint(
                                    result.getLong("id"),
                                    result.getLong("trip_id"),
                                    result.getString("type"),
                                    result.getString("value")
                            )
                    );
                }
            }
        }

        return constraints;
    }

    public void saveSettings(
            long tripId,
            long userId,
            List<Preference> preferences,
            List<TravelConstraint> constraints
    ) throws SQLException {

        try (Connection connection =
                     databaseManager.getConnection()) {

            connection.setAutoCommit(false);

            try {

                requireOwnership(
                        connection,
                        tripId,
                        userId
                );

                deletePreferences(
                        connection, tripId
                );

                deleteConstraints(
                        connection, tripId
                );

                insertPreferences(
                        connection,
                        tripId,
                        preferences
                );

                insertConstraints(
                        connection,
                        tripId,
                        constraints
                );

                invalidatePlans(
                        connection,
                        tripId
                );

                connection.commit();

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;

            } finally {

                connection.setAutoCommit(true);
            }
        }
    }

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

    private void deletePreferences(
            Connection connection,
            long tripId
    ) throws SQLException {

        String sql = """
                DELETE FROM preferences
                WHERE trip_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, tripId);
            statement.executeUpdate();
        }
    }

    private void deleteConstraints(
            Connection connection,
            long tripId
    ) throws SQLException {

        String sql = """
                DELETE FROM travel_constraints
                WHERE trip_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, tripId);
            statement.executeUpdate();
        }
    }

    private void insertPreferences(
            Connection connection,
            long tripId,
            List<Preference> preferences
    ) throws SQLException {

        String sql = """
                INSERT INTO preferences
                (trip_id, category_id, weight)
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (Preference preference : preferences) {

                statement.setLong(1, tripId);

                statement.setLong(
                        2,
                        preference.category().id()
                );

                statement.setDouble(
                        3,
                        preference.weight()
                );

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private void insertConstraints(
            Connection connection,
            long tripId,
            List<TravelConstraint> constraints
    ) throws SQLException {

        String sql = """
                INSERT INTO travel_constraints
                (trip_id, type, value)
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (TravelConstraint constraint : constraints) {

                statement.setLong(1, tripId);

                statement.setString(
                        2,
                        constraint.type()
                );

                statement.setString(
                        3,
                        constraint.value()
                );

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private void invalidatePlans(
            Connection connection,
            long tripId
    ) throws SQLException {

        String sql = """
                UPDATE travel_plans
                SET valid = 0
                WHERE trip_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, tripId);
            statement.executeUpdate();
        }
    }
}
