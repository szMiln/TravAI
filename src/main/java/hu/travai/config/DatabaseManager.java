
package hu.travai.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private final Path databasePath;
    private final String databaseUrl;

    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath
                .toAbsolutePath()
                .normalize();

        this.databaseUrl = "jdbc:sqlite:" + this.databasePath;
    }

    public Connection getConnection() throws SQLException {
        Connection connection =
                DriverManager.getConnection(databaseUrl);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    public void initializeDatabase()
            throws SQLException, IOException {

        Files.createDirectories(databasePath.getParent());

        try (Connection connection = getConnection()) {

            executeSqlScript(connection, "/sql/schema.sql");
            executeSqlScript(connection, "/sql/seed.sql");

            System.out.println("Database initialized successfully.");
        }
    }

    private void executeSqlScript(
            Connection connection,
            String resourcePath
    ) throws SQLException, IOException {

        String script;

        try (InputStream input =
                     DatabaseManager.class.getResourceAsStream(resourcePath)) {

            if (input == null) {
                throw new IOException(
                        "SQL resource not found: " + resourcePath
                );
            }

            script = new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );
        }

        // Remove single-line SQL comments.
        script = script.replaceAll("(?m)^\\s*--.*$", "");

        connection.setAutoCommit(false);

        try (Statement statement = connection.createStatement()) {

            for (String command : script.split(";")) {

                String sql = command.trim();

                if (sql.isEmpty()
                        || sql.equalsIgnoreCase("BEGIN TRANSACTION")
                        || sql.equalsIgnoreCase("COMMIT")
                        || sql.toUpperCase(java.util.Locale.ROOT)
                        .startsWith("PRAGMA FOREIGN_KEYS")) {
                    continue;
                }

                statement.execute(sql);
            }

            connection.commit();

        } catch (SQLException e) {

            connection.rollback();
            throw e;

        } finally {

            connection.setAutoCommit(true);
        }
    }

    public Path getDatabasePath() {
        return databasePath;
    }
}
