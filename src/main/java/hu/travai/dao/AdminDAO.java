
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.Role;

import java.sql.*;

public class AdminDAO {

    private final DatabaseManager databaseManager;

    public AdminDAO(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public boolean updateUserAccess(
            long userId,
            Role role,
            boolean active
    ) throws SQLException {

        String sql = """
                UPDATE users
                SET role = ?, active = ?
                WHERE id = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, role.name());
            statement.setInt(2, active ? 1 : 0);
            statement.setLong(3, userId);

            return statement.executeUpdate() == 1;
        }
    }

    public void insertDestination(
            String name,
            String country
    ) throws SQLException {

        String sql = """
                INSERT INTO destinations
                (name, country)
                VALUES (?, ?)
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, name);
            statement.setString(2, country);

            statement.executeUpdate();
        }
    }

    public void insertAttraction(
            long destinationId,
            long categoryId,
            String name,
            long price,
            int duration,
            String openingTime,
            String closingTime
    ) throws SQLException {

        String sql = """
                INSERT INTO attractions
                (destination_id, category_id, name,
                 price, duration_minutes,
                 opening_time, closing_time)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, destinationId);
            statement.setLong(2, categoryId);
            statement.setString(3, name);
            statement.setLong(4, price);
            statement.setInt(5, duration);
            statement.setString(6, openingTime);
            statement.setString(7, closingTime);

            statement.executeUpdate();
        }
    }
}
