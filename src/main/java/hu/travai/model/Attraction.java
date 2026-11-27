
package hu.travai.model;

import java.math.BigDecimal;
import java.time.LocalTime;

public record Attraction(
        long id,
        long destinationId,
        AttractionCategory category,
        String name,
        BigDecimal price,
        int durationMinutes,
        LocalTime openingTime,
        LocalTime closingTime
) {

    public BigDecimal calculateCost(int travelerCount) {

        return price.multiply(
                BigDecimal.valueOf(travelerCount)
        );
    }

    public boolean isAvailableAt(LocalTime startTime) {

        long startSeconds = startTime.toSecondOfDay();

        long endSeconds = startSeconds
                + durationMinutes * 60L;

        return !startTime.isBefore(openingTime)
                && endSeconds <= closingTime.toSecondOfDay();
    }

    @Override
    public String toString() {
        return name;
    }
}
