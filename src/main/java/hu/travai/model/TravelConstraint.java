
package hu.travai.model;

public record TravelConstraint(
        long id,
        long tripId,
        String type,
        String value
) {
}
