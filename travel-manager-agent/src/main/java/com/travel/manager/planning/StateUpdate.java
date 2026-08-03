package com.travel.manager.planning;

import com.travel.manager.intent.TravelSlots;

import java.util.List;

public record StateUpdate(
        TravelSlots setSlots,
        List<String> clearFields,
        List<String> preferencesToAdd,
        List<String> preferencesToRemove,
        List<String> constraintsToAdd,
        List<String> constraintsToRemove) {

    public StateUpdate {
        setSlots = setSlots == null ? TravelSlots.empty() : setSlots;
        clearFields = clearFields == null ? List.of() : List.copyOf(clearFields);
        preferencesToAdd = preferencesToAdd == null ? List.of() : List.copyOf(preferencesToAdd);
        preferencesToRemove = preferencesToRemove == null ? List.of() : List.copyOf(preferencesToRemove);
        constraintsToAdd = constraintsToAdd == null ? List.of() : List.copyOf(constraintsToAdd);
        constraintsToRemove = constraintsToRemove == null ? List.of() : List.copyOf(constraintsToRemove);
    }

    public static StateUpdate slots(TravelSlots slots) {
        return new StateUpdate(slots, List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
