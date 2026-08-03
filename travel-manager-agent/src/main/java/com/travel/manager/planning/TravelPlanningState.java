package com.travel.manager.planning;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.travel.manager.intent.TravelIntent;
import com.travel.manager.intent.TravelSlots;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TravelPlanningState(
        String sessionId,
        long version,
        TravelIntent primaryIntent,
        List<TravelIntent> activeIntents,
        TravelSlots slots,
        List<String> preferences,
        List<String> constraints,
        List<String> missingSlots,
        PlanningStage stage,
        LocalDateTime updatedAt) {

    public TravelPlanningState {
        activeIntents = activeIntents == null ? List.of() : List.copyOf(new LinkedHashSet<>(activeIntents));
        slots = slots == null ? TravelSlots.empty() : slots;
        preferences = preferences == null ? List.of() : List.copyOf(preferences);
        constraints = constraints == null ? List.of() : List.copyOf(constraints);
        missingSlots = missingSlots == null ? List.of() : List.copyOf(new LinkedHashSet<>(missingSlots));
        stage = stage == null ? PlanningStage.COLLECTING_REQUIREMENTS : stage;
        updatedAt = updatedAt == null ? LocalDateTime.now() : updatedAt;
    }

    public static TravelPlanningState empty(String sessionId) {
        return new TravelPlanningState(sessionId, 0, null, List.of(), TravelSlots.empty(), List.of(), List.of(),
                List.of(), PlanningStage.COLLECTING_REQUIREMENTS, LocalDateTime.now());
    }
}
