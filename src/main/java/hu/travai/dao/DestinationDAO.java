
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.Destination;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DestinationDAO {

    private final DatabaseManager databaseManager;

    public DestinationDAO(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<Destination> findAll() throws SQLException {

        List<Destination> destinations = new ArrayList<>();

        String sql = """
                SELECT id, name, country
                FROM destinations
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
                destinations.add(mapDestination(result));
            }
        }

        return destinations;
    }

    public Optional<Destination> findById(long id)
            throws SQLException {

        String sql = """
                SELECT id, name, country
                FROM destinations
                WHERE id = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, id);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(
                            mapDestination(result)
                    );
                }

                return Optional.empty();
            }
        }
    }

    private Destination mapDestination(ResultSet result)
            throws SQLException {

        return new Destination(
                result.getLong("id"),
                result.getString("name"),
                result.getString("country")
        );
    }
}
