
package hu.travai.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Trip {

    private long id;
    private long userId;
    private Destination destination;
    private String name;
    private LocalDate startDate;
    private LocalDate endDate;
    private int travelerCount;
    private BigDecimal budget;

    public Trip() {
    }

    public Trip(
            long id,
            long userId,
            Destination destination,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            int travelerCount,
            BigDecimal budget
    ) {
        this.id = id;
        this.userId = userId;
        this.destination = destination;
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.travelerCount = travelerCount;
        this.budget = budget;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public Destination getDestination() {
        return destination;
    }

    public void setDestination(Destination destination) {
        this.destination = destination;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public int getTravelerCount() {
        return travelerCount;
    }

    public void setTravelerCount(int travelerCount) {
        this.travelerCount = travelerCount;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    public long getDurationDays() {

        if (startDate == null || endDate == null
                || endDate.isBefore(startDate)) {
            return 0;
        }

        return ChronoUnit.DAYS.between(
                startDate, endDate
        ) + 1;
    }

    public long getNumberOfNights() {

        if (startDate == null || endDate == null
                || endDate.isBefore(startDate)) {
            return 0;
        }

        return ChronoUnit.DAYS.between(
                startDate, endDate
        );
    }

    @Override
    public String toString() {
        return name;
    }
}
