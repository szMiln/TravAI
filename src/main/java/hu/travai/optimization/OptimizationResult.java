
package hu.travai.optimization;

import hu.travai.model.TravelPlan;

import java.util.List;

public record OptimizationResult(
        List<TravelPlan> plans,
        List<String> messages
) {

    public OptimizationResult {

        plans = List.copyOf(plans);

        messages = List.copyOf(messages);
    }

    public boolean hasValidPlans() {
        return !plans.isEmpty();
    }

    public boolean hasAllProfiles() {
        return plans.size() == 3;
    }
}
