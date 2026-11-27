
package hu.travai.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ItineraryDay {

    private long id;

    private final LocalDate date;
    private final int availableMinutes;

    private final List<ItineraryItem> items =
            new ArrayList<>();

    public ItineraryDay(
            long id,
            LocalDate date,
            int availableMinutes
    ) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "Date must not be null."
            );
        }

        if (availableMinutes < 1
                || availableMinutes > 1440) {

            throw new IllegalArgumentException(
                    "Invalid available minutes."
            );
        }

        this.id = id;
        this.date = date;
        this.availableMinutes = availableMinutes;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getAvailableMinutes() {
        return availableMinutes;
    }

    public List<ItineraryItem> getItems() {
        return List.copyOf(items);
    }

    public void addItem(ItineraryItem item) {

        items.add(
                java.util.Objects.requireNonNull(item)
        );

        items.sort(
                Comparator.comparing(
                        ItineraryItem::startTime
                )
        );
    }

    public boolean removeItem(ItineraryItem item) {
        return items.remove(item);
    }

    public long getUsedMinutes() {

        return items.stream()
                .mapToLong(
                        ItineraryItem::getDurationMinutes
                )
                .sum();
    }

    public long getRemainingMinutes() {

        return availableMinutes
                - getUsedMinutes();
    }

    public BigDecimal getTotalCost() {

        return items.stream()
                .map(ItineraryItem::cost)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    public boolean hasOverlaps() {

        for (int i = 0; i < items.size(); i++) {

            for (int j = i + 1; j < items.size(); j++) {

                if (items.get(i)
                        .overlaps(items.get(j))) {

                    return true;
                }
            }
        }

        return false;
    }
}
