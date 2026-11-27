
package hu.travai.model;

import java.math.BigDecimal;

public record Expense(
        long id,
        long travelPlanId,
        ExpenseCategory category,
        String description,
        BigDecimal estimatedAmount,
        BigDecimal actualAmount
) {

    public Expense {

        if (estimatedAmount == null
                || estimatedAmount.signum() < 0) {

            throw new IllegalArgumentException(
                    "Estimated amount must not be negative."
            );
        }

        if (actualAmount != null
                && actualAmount.signum() < 0) {

            throw new IllegalArgumentException(
                    "Actual amount must not be negative."
            );
        }
    }

    public boolean hasActualAmount() {
        return actualAmount != null;
    }

    public BigDecimal getDifference() {

        if (actualAmount == null) {
            return BigDecimal.ZERO;
        }

        return actualAmount.subtract(estimatedAmount);
    }

    public BigDecimal getEffectiveAmount() {

        return actualAmount != null
                ? actualAmount
                : estimatedAmount;
    }
}
