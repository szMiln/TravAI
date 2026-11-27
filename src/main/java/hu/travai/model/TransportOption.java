
package hu.travai.model;

import java.math.BigDecimal;

public record TransportOption(
        long id,
        long destinationId,
        String name,
        String type,
        BigDecimal price,
        int durationMinutes
) {

    public BigDecimal calculateCost(int travelerCount) {

        return price.multiply(
                BigDecimal.valueOf(travelerCount)
        );
    }

    @Override
    public String toString() {
        return name;
    }
}
