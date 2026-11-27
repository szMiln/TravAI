
package hu.travai.dao;

import hu.travai.config.DatabaseManager;
import hu.travai.model.Role;
import hu.travai.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAO {

    private final DatabaseManager databaseManager;

    public UserDAO(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void insert(User user) throws SQLException {

        String sql = """
                INSERT INTO users
                (username, email, password_hash, role, active)
                VALUES (?, ?, ?, ?, ?)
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

            statement.setString(1, user.getUsername());
            statement.setString(2, user.getEmail());
            statement.setString(3, user.getPasswordHash());
            statement.setString(4, user.getRole().name());
            statement.setBoolean(5, user.isActive());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getLong(1));
                }
            }
        }
    }

    public void update(User user) throws SQLException {

        String sql = """
                UPDATE users
                SET username = ?,
                    email = ?,
                    password_hash = ?,
                    role = ?,
                    active = ?
                WHERE id = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, user.getUsername());
            statement.setString(2, user.getEmail());
            statement.setString(3, user.getPasswordHash());
            statement.setString(4, user.getRole().name());
            statement.setBoolean(5, user.isActive());
            statement.setLong(6, user.getId());

            statement.executeUpdate();
        }
    }

    public Optional<User> findById(long id)
            throws SQLException {

        String sql = """
                SELECT * FROM users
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
                    return Optional.of(mapUser(result));
                }

                return Optional.empty();
            }
        }
    }

    public Optional<User> findByUsername(String username)
            throws SQLException {

        String sql = """
                SELECT * FROM users
                WHERE username = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, username);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(mapUser(result));
                }

                return Optional.empty();
            }
        }
    }

    public Optional<User> findByEmail(String email)
            throws SQLException {

        String sql = """
                SELECT * FROM users
                WHERE email = ?
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(mapUser(result));
                }

                return Optional.empty();
            }
        }
    }

    public List<User> findAll() throws SQLException {

        List<User> users = new ArrayList<>();

        String sql = """
                SELECT * FROM users
                ORDER BY username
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
                users.add(mapUser(result));
            }
        }

        return users;
    }

    private User mapUser(ResultSet result)
            throws SQLException {

        return new User(
                result.getLong("id"),
                result.getString("username"),
                result.getString("email"),
                result.getString("password_hash"),
                Role.valueOf(result.getString("role")),
                result.getBoolean("active")
        );
    }
}
