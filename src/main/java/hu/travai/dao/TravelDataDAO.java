
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.*;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class TravelDataDAO {

    private final DatabaseManager databaseManager;

    public TravelDataDAO(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<AttractionCategory> findCategories()
            throws SQLException {

        String sql = """
                SELECT id, name
                FROM attraction_categories
                ORDER BY name
                """;

        List<AttractionCategory> categories =
                new ArrayList<>();

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()
        ) {

            while (result.next()) {

                categories.add(
                        new AttractionCategory(
                                result.getLong("id"),
                                result.getString("name")
                        )
                );
            }
        }

        return categories;
    }

    public List<Attraction> findAttractions(
            long destinationId
    ) throws SQLException {

        String sql = """
                SELECT a.*,
                       c.name AS category_name
                FROM attractions a
                JOIN attraction_categories c
                    ON a.category_id = c.id
                WHERE a.destination_id = ?
                ORDER BY a.name
                """;

        List<Attraction> attractions =
                new ArrayList<>();

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, destinationId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    AttractionCategory category =
                            new AttractionCategory(
                                    result.getLong("category_id"),
                                    result.getString("category_name")
                            );

                    attractions.add(
                            new Attraction(
                                    result.getLong("id"),
                                    result.getLong("destination_id"),
                                    category,
                                    result.getString("name"),
                                    BigDecimal.valueOf(
                                            result.getLong("price")
                                    ),
                                    result.getInt("duration_minutes"),
                                    LocalTime.parse(
                                            result.getString("opening_time")
                                    ),
                                    LocalTime.parse(
                                            result.getString("closing_time")
                                    )
                            )
                    );
                }
            }
        }

        return attractions;
    }

    public List<Accommodation> findAccommodations(
            long destinationId
    ) throws SQLException {

        String sql = """
                SELECT *
                FROM accommodations
                WHERE destination_id = ?
                ORDER BY price_per_night, id
                """;

        List<Accommodation> accommodations =
                new ArrayList<>();

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, destinationId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    accommodations.add(
                            new Accommodation(
                                    result.getLong("id"),
                                    result.getLong("destination_id"),
                                    result.getString("name"),
                                    BigDecimal.valueOf(
                                            result.getLong("price_per_night")
                                    ),
                                    result.getInt("capacity")
                            )
                    );
                }
            }
        }

        return accommodations;
    }

    public List<TransportOption> findTransportOptions(
            long destinationId
    ) throws SQLException {

        String sql = """
                SELECT *
                FROM transport_options
                WHERE destination_id = ?
                ORDER BY price, id
                """;

        List<TransportOption> transportOptions =
                new ArrayList<>();

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, destinationId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    transportOptions.add(
                            new TransportOption(
                                    result.getLong("id"),
                                    result.getLong("destination_id"),
                                    result.getString("name"),
                                    result.getString("type"),
                                    BigDecimal.valueOf(
                                            result.getLong("price")
                                    ),
                                    result.getInt("duration_minutes")
                            )
                    );
                }
            }
        }

        return transportOptions;
    }
}
