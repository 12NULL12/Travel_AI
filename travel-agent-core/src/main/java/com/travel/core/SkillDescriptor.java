package com.travel.core;

import java.util.Objects;

public record SkillDescriptor(
        String id,
        String displayName,
        String description,
        Type type,
        String toolName,
        String resourcePath,
        Availability availability,
        String unavailableReason) {

    public SkillDescriptor {
        id = requireText(id, "id");
        displayName = requireText(displayName, "displayName");
        description = requireText(description, "description");
        type = Objects.requireNonNull(type, "type");
        toolName = requireText(toolName, "toolName");
        resourcePath = requireText(resourcePath, "resourcePath");
        availability = Objects.requireNonNull(availability, "availability");
        unavailableReason = unavailableReason == null ? "" : unavailableReason.trim();
        if (availability == Availability.UNAVAILABLE && unavailableReason.isEmpty()) {
            throw new IllegalArgumentException("不可用 Skill 必须提供 unavailableReason: " + id);
        }
        if (availability == Availability.AVAILABLE && !unavailableReason.isEmpty()) {
            throw new IllegalArgumentException("可用 Skill 不应提供 unavailableReason: " + id);
        }
    }

    public static SkillDescriptor available(
            String id, String displayName, String description, Type type, String toolName) {
        return new SkillDescriptor(
                id, displayName, description, type, toolName, resourcePath(id), Availability.AVAILABLE, "");
    }

    public static SkillDescriptor unavailable(
            String id,
            String displayName,
            String description,
            Type type,
            String toolName,
            String unavailableReason) {
        return new SkillDescriptor(
                id, displayName, description, type, toolName, resourcePath(id), Availability.UNAVAILABLE, unavailableReason);
    }

    private static String resourcePath(String id) {
        return "META-INF/travel/skills/" + requireText(id, "id") + "/SKILL.md";
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " 不能为空");
        }
        return value.trim();
    }

    public enum Type {
        EXPERT,
        TOOL
    }

    public enum Availability {
        AVAILABLE,
        UNAVAILABLE
    }
}
