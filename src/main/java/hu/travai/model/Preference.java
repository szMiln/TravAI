
package hu.travai.model;

public record Preference(
        long id,
        long tripId,
        AttractionCategory category,
        double weight
) {

    public Preference {

        if (!Double.isFinite(weight)
                || weight < 0.0
                || weight > 1.0) {

            throw new IllegalArgumentException(
                    "Preference weight must be between 0 and 1."
            );
        }
    }
}
