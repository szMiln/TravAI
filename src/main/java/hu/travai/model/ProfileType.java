
package hu.travai.model;

public enum ProfileType {

    ECONOMY(0.60, 0.15, 0.15, 0.10),

    BALANCED(0.30, 0.30, 0.20, 0.20),

    EXPERIENCE(0.15, 0.60, 0.15, 0.10);

    private final double costWeight;
    private final double preferenceWeight;
    private final double timeWeight;
    private final double comfortWeight;

    ProfileType(
            double costWeight,
            double preferenceWeight,
            double timeWeight,
            double comfortWeight
    ) {

        this.costWeight = costWeight;
        this.preferenceWeight = preferenceWeight;
        this.timeWeight = timeWeight;
        this.comfortWeight = comfortWeight;
    }

    public double getCostWeight() {
        return costWeight;
    }

    public double getPreferenceWeight() {
        return preferenceWeight;
    }

    public double getTimeWeight() {
        return timeWeight;
    }

    public double getComfortWeight() {
        return comfortWeight;
    }
}
