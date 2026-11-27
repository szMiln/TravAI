
package hu.travai.service;

import hu.travai.dao.*;
import hu.travai.model.*;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;

public class AdminService {

    private final AuthService authService;
    private final UserDAO userDAO;
    private final AdminDAO adminDAO;
    private final DestinationDAO destinationDAO;
    private final TravelDataDAO travelDataDAO;

    public AdminService(
            AuthService authService,
            UserDAO userDAO,
            AdminDAO adminDAO,
            DestinationDAO destinationDAO,
            TravelDataDAO travelDataDAO
    ) {

        this.authService = authService;
        this.userDAO = userDAO;
        this.adminDAO = adminDAO;
        this.destinationDAO = destinationDAO;
        this.travelDataDAO = travelDataDAO;
    }

    private void requireAdmin() throws SQLException {

        if (!authService.isLoggedIn()) {
            throw new SecurityException("Access denied.");
        }

        User user = userDAO.findById(
                authService.getCurrentUser().getId()
        ).orElseThrow(() ->
                new SecurityException("Account not found.")
        );

        if (!user.isActive()
                || user.getRole() != Role.ADMIN) {

            throw new SecurityException(
                    "Administrator access required."
            );
        }
    }

    public List<User> getUsers() throws SQLException {

        requireAdmin();

        return userDAO.findAll();
    }

    public boolean updateUserAccess(
            long userId,
            Role role,
            boolean active
    ) throws SQLException {

        requireAdmin();

        if (role == null) {
            throw new IllegalArgumentException(
                    "Select a role."
            );
        }

        if (userId == authService.getCurrentUser().getId()
                && (role != Role.ADMIN || !active)) {

            throw new IllegalArgumentException(
                    "You cannot disable or demote your own account."
            );
        }

        return adminDAO.updateUserAccess(
                userId, role, active
        );
    }

    public List<Destination> getDestinations()
            throws SQLException {

        requireAdmin();

        return destinationDAO.findAll();
    }

    public List<AttractionCategory> getCategories()
            throws SQLException {

        requireAdmin();

        return travelDataDAO.findCategories();
    }

    public List<Attraction> getAttractions(
            long destinationId
    ) throws SQLException {

        requireAdmin();

        return travelDataDAO.findAttractions(
                destinationId
        );
    }

    public void addDestination(
            String name,
            String country
    ) throws SQLException {

        requireAdmin();

        validateText(name);
        validateText(country);

        adminDAO.insertDestination(
                name.trim(),
                country.trim()
        );
    }

    public void addAttraction(
            Destination destination,
            AttractionCategory category,
            String name,
            long price,
            int duration,
            LocalTime opening,
            LocalTime closing
    ) throws SQLException {

        requireAdmin();

        validateText(name);

        if (destination == null || category == null) {

            throw new IllegalArgumentException(
                    "Select a destination and category."
            );
        }

        if (price < 0 || duration < 1
                || duration > 1440) {

            throw new IllegalArgumentException(
                    "Invalid price or duration."
            );
        }

        if (opening == null || closing == null
                || !closing.isAfter(opening)) {

            throw new IllegalArgumentException(
                    "Invalid opening hours."
            );
        }

        if (java.time.Duration.between(
                opening, closing
        ).toMinutes() < duration) {

            throw new IllegalArgumentException(
                    "Visit duration exceeds opening hours."
            );
        }

        adminDAO.insertAttraction(
                destination.getId(),
                category.id(),
                name.trim(),
                price,
                duration,
                opening.toString(),
                closing.toString()
        );
    }

    private void validateText(String text) {

        if (text == null
                || text.isBlank()
                || text.length() > 150) {

            throw new IllegalArgumentException(
                    "Enter a valid name (1-150 characters)."
            );
        }
    }
}
