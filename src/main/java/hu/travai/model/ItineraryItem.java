
package hu.travai.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalTime;

public record ItineraryItem(
        long id,
        Attraction attraction,
        String name,
        LocalTime startTime,
        LocalTime endTime,
        BigDecimal cost
) {

    public ItineraryItem {

        if (startTime == null
                || endTime == null
                || !endTime.isAfter(startTime)) {

            throw new IllegalArgumentException(
                    "Invalid itinerary item time."
            );
        }

        if (cost == null || cost.signum() < 0) {

            throw new IllegalArgumentException(
                    "Item cost must not be negative."
            );
        }
    }

    public long getDurationMinutes() {

        return Duration.between(
                startTime,
                endTime
        ).toMinutes();
    }

    public boolean overlaps(ItineraryItem other) {

        return startTime.isBefore(other.endTime())
                && other.startTime().isBefore(endTime);
    }

    public boolean isAttraction() {
        return attraction != null;
    }
}
