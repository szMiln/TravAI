
package hu.travai.model;

import java.math.BigDecimal;

public record Accommodation(
        long id,
        long destinationId,
        String name,
        BigDecimal pricePerNight,
        int capacity
) {

    public boolean canAccommodate(int travelerCount) {

        return travelerCount > 0
                && travelerCount <= capacity;
    }

    public BigDecimal calculateCost(long nights) {

        return pricePerNight.multiply(
                BigDecimal.valueOf(nights)
        );
    }

    @Override
    public String toString() {
        return name;
    }
}
