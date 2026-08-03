package com.travel.manager.intent;

import java.util.List;

public record RouteDecision(
        boolean constrained,
        List<String> allowedSkillIds,
        List<String> unavailableSkillIds,
        String systemMessage) {

    public RouteDecision {
        allowedSkillIds = allowedSkillIds == null ? List.of() : List.copyOf(allowedSkillIds);
        unavailableSkillIds = unavailableSkillIds == null ? List.of() : List.copyOf(unavailableSkillIds);
        systemMessage = systemMessage == null ? "" : systemMessage;
    }

    public static RouteDecision unconstrained() {
        return new RouteDecision(false, List.of(), List.of(), "");
    }
}
