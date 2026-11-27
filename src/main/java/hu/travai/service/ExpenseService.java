
package hu.travai.service;

import hu.travai.dao.ExpenseDAO;
import hu.travai.model.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class ExpenseService {

    private final ExpenseDAO expenseDAO;
    private final AuthService authService;

    public ExpenseService(
            ExpenseDAO expenseDAO,
            AuthService authService
    ) {

        this.expenseDAO = expenseDAO;
        this.authService = authService;
    }

    public List<ExpenseCategory> getCategories()
            throws SQLException {

        requireUserId();

        return expenseDAO.findCategories();
    }

    public boolean addExpense(
            long planId,
            ExpenseCategory category,
            String description,
            BigDecimal estimated,
            BigDecimal actual
    ) throws SQLException {

        long userId = requireUserId();

        if (category == null) {

            throw new IllegalArgumentException(
                    "Select an expense category."
            );
        }

        if (description == null
                || description.isBlank()
                || description.length() > 200) {

            throw new IllegalArgumentException(
                    "Enter a description (1-200 characters)."
            );
        }

        validateAmount(estimated);

        if (actual != null) {
            validateAmount(actual);
        }

        Expense expense = new Expense(
                0,
                planId,
                category,
                description.trim(),
                estimated,
                actual
        );

        return expenseDAO.insert(
                expense,
                userId
        );
    }

    public boolean deleteExpense(
            long expenseId
    ) throws SQLException {

        return expenseDAO.delete(
                expenseId,
                requireUserId()
        );
    }

    public boolean updateActualAmount(
            long expenseId,
            BigDecimal actual
    ) throws SQLException {

        long userId = requireUserId();

        if (actual != null) {
            validateAmount(actual);
        }

        return expenseDAO.updateActualAmount(
                expenseId,
                actual == null
                        ? null
                        : actual.longValueExact(),
                userId
        );
    }

    private void validateAmount(BigDecimal amount) {

        if (amount == null || amount.signum() < 0) {

            throw new IllegalArgumentException(
                    "Amount must not be negative."
            );
        }

        try {

            amount.longValueExact();

        } catch (ArithmeticException e) {

            throw new IllegalArgumentException(
                    "Enter a valid whole HUF amount."
            );
        }
    }

    private long requireUserId() {

        if (!authService.isLoggedIn()) {

            throw new IllegalStateException(
                    "User is not logged in."
            );
        }

        return authService.getCurrentUser().getId();
    }
}
