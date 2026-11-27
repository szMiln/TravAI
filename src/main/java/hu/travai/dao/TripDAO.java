
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.Destination;
import hu.travai.model.Trip;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TripDAO {

    private final DatabaseManager databaseManager;

    private static final String SELECT_TRIP = """
            SELECT t.*,
                   d.name AS destination_name,
                   d.country AS destination_country
            FROM trips t
            INNER JOIN destinations d
                ON t.destination_id = d.id
            """;

    public TripDAO(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void insert(Trip trip) throws SQLException {

        String sql = """
                INSERT INTO trips
                (user_id, destination_id, name,
                 start_date, end_date, traveler_count, budget)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(
                                sql,
                                Statement.RETURN_GENERATED_KEYS
                        )
        ) {

            statement.setLong(1, trip.getUserId());
            statement.setLong(2, trip.getDestination().getId());
            statement.setString(3, trip.getName());
            statement.setString(4, trip.getStartDate().toString());
            statement.setString(5, trip.getEndDate().toString());
            statement.setInt(6, trip.getTravelerCount());
            statement.setLong(7, trip.getBudget().longValueExact());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (keys.next()) {
                    trip.setId(keys.getLong(1));
                }
            }
        }
    }

    public boolean update(Trip trip) throws SQLException {

        String sql = """
                UPDATE trips
                SET destination_id = ?,
                    name = ?,
                    start_date = ?,
                    end_date = ?,
                    traveler_count = ?,
                    budget = ?
                WHERE id = ? AND user_id = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, trip.getDestination().getId());
            statement.setString(2, trip.getName());
            statement.setString(3, trip.getStartDate().toString());
            statement.setString(4, trip.getEndDate().toString());
            statement.setInt(5, trip.getTravelerCount());
            statement.setLong(6, trip.getBudget().longValueExact());
            statement.setLong(7, trip.getId());
            statement.setLong(8, trip.getUserId());

            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(long tripId, long userId)
            throws SQLException {

        String sql = """
                DELETE FROM trips
                WHERE id = ? AND user_id = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, tripId);
            statement.setLong(2, userId);

            return statement.executeUpdate() == 1;
        }
    }

    public Optional<Trip> findById(long tripId, long userId)
            throws SQLException {

        String sql = SELECT_TRIP
                + " WHERE t.id = ? AND t.user_id = ?";

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, tripId);
            statement.setLong(2, userId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(mapTrip(result));
                }

                return Optional.empty();
            }
        }
    }

    public List<Trip> findByUserId(long userId)
            throws SQLException {

        List<Trip> trips = new ArrayList<>();

        String sql = SELECT_TRIP
                + """
                   WHERE t.user_id = ?
                   ORDER BY t.start_date, t.id
                   """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    trips.add(mapTrip(result));
                }
            }
        }

        return trips;
    }

    public boolean hasSavedPlans(
            long tripId,
            long userId
    ) throws SQLException {

        String sql = """
            SELECT 1
            FROM travel_plans p
            JOIN trips t ON p.trip_id = t.id
            WHERE p.trip_id = ?
              AND t.user_id = ?
            LIMIT 1
            """;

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

                return result.next();
            }
        }
    }

    private Trip mapTrip(ResultSet result)
            throws SQLException {

        Destination destination = new Destination(
                result.getLong("destination_id"),
                result.getString("destination_name"),
                result.getString("destination_country")
        );

        return new Trip(
                result.getLong("id"),
                result.getLong("user_id"),
                destination,
                result.getString("name"),
                LocalDate.parse(result.getString("start_date")),
                LocalDate.parse(result.getString("end_date")),
                result.getInt("traveler_count"),
                BigDecimal.valueOf(result.getLong("budget"))
        );
    }
}
