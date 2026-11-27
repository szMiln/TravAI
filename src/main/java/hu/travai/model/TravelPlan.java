
package hu.travai.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class TravelPlan {

    private long id;

    private final Trip trip;
    private final ProfileType profileType;

    private Accommodation accommodation;

    private BigDecimal totalCost = BigDecimal.ZERO;

    private double score;
    private boolean valid;

    private final List<TransportOption> transportOptions =
            new ArrayList<>();

    private final List<ItineraryDay> days =
            new ArrayList<>();

    private final List<Expense> expenses =
            new ArrayList<>();

    public TravelPlan(
            long id,
            Trip trip,
            ProfileType profileType
    ) {

        this.id = id;
        this.trip = Objects.requireNonNull(trip);
        this.profileType =
                Objects.requireNonNull(profileType);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Trip getTrip() {
        return trip;
    }

    public ProfileType getProfileType() {
        return profileType;
    }

    public Accommodation getAccommodation() {
        return accommodation;
    }

    public void setAccommodation(
            Accommodation accommodation
    ) {
        this.accommodation = accommodation;
        this.valid = false;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(BigDecimal totalCost) {

        if (totalCost == null
                || totalCost.signum() < 0) {

            throw new IllegalArgumentException(
                    "Invalid total cost."
            );
        }

        this.totalCost = totalCost;
        this.valid = false;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {

        if (!Double.isFinite(score)
                || score < 0
                || score > 1) {

            throw new IllegalArgumentException(
                    "Score must be between 0 and 1."
            );
        }

        this.score = score;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public List<TransportOption> getTransportOptions() {
        return List.copyOf(transportOptions);
    }

    public void addTransportOption(
            TransportOption transportOption
    ) {

        Objects.requireNonNull(transportOption);

        boolean exists = transportOptions.stream()
                .anyMatch(option ->
                        option.id() == transportOption.id());

        if (!exists) {
            transportOptions.add(transportOption);
            valid = false;
        }
    }

    public boolean removeTransportOption(
            TransportOption transportOption
    ) {

        boolean removed =
                transportOptions.remove(transportOption);

        if (removed) {
            valid = false;
        }

        return removed;
    }

    public List<ItineraryDay> getDays() {
        return List.copyOf(days);
    }

    public void addDay(ItineraryDay day) {

        Objects.requireNonNull(day);

        boolean exists = days.stream()
                .anyMatch(existing ->
                        existing.getDate().equals(
                                day.getDate()
                        ));

        if (exists) {

            throw new IllegalArgumentException(
                    "Itinerary date already exists."
            );
        }

        days.add(day);

        days.sort(
                Comparator.comparing(
                        ItineraryDay::getDate
                )
        );

        valid = false;
    }

    public List<Expense> getExpenses() {
        return List.copyOf(expenses);
    }

    public void addExpense(Expense expense) {

        expenses.add(
                Objects.requireNonNull(expense)
        );

        valid = false;
    }

    public int getAttractionCount() {

        return (int) days.stream()
                .flatMap(day ->
                        day.getItems().stream())
                .filter(ItineraryItem::isAttraction)
                .count();
    }

    public long getTotalUsedMinutes() {

        return days.stream()
                .mapToLong(
                        ItineraryDay::getUsedMinutes
                )
                .sum();
    }

    @Override
    public String toString() {

        return profileType.name()
                + " - "
                + trip.getName();
    }
}
